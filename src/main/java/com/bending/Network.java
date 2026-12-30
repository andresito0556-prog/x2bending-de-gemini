package com.bending;

import com.bending.client.ClientState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.List;
import java.util.function.Supplier;

public final class Network {
    private static final SimpleChannel CH = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Bending.ID, "main"), () -> "1", "1"::equals, "1"::equals);

    /** C2S. type: 0 lanzar(1/0), 1 ciclar(+1/-1), 2 elegir habilidad, 3 elegir elemento, 4 doble salto */
    public record Action(int type, int value) {}
    public record Sync(int element, float chi, int selected, int[] xp, int[] cooldown, boolean open) {}
    public record Anim(int entity, int anim, int duration) {}
    public record Boost(double y) {}

    public static void register() {
        CH.registerMessage(0, Action.class,
                (m, b) -> { b.writeByte(m.type); b.writeByte(m.value); },
                b -> new Action(b.readByte(), b.readByte()), Network::onAction);
        CH.registerMessage(1, Sync.class, (m, b) -> {
                    b.writeByte(m.element); b.writeFloat(m.chi); b.writeByte(m.selected);
                    b.writeVarIntArray(m.xp); b.writeVarIntArray(m.cooldown); b.writeBoolean(m.open);
                }, b -> new Sync(b.readByte(), b.readFloat(), b.readByte(),
                        b.readVarIntArray(), b.readVarIntArray(), b.readBoolean()),
                (m, c) -> client(c, () -> ClientState.sync(m)));
        CH.registerMessage(2, Anim.class,
                (m, b) -> { b.writeVarInt(m.entity); b.writeByte(m.anim); b.writeVarInt(m.duration); },
                b -> new Anim(b.readVarInt(), b.readByte(), b.readVarInt()),
                (m, c) -> client(c, () -> ClientState.anim(m)));
        CH.registerMessage(3, Boost.class, (m, b) -> b.writeDouble(m.y), b -> new Boost(b.readDouble()),
                (m, c) -> client(c, () -> ClientState.boost(m.y)));
    }

    private static void client(Supplier<NetworkEvent.Context> c, Runnable r) {
        c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> r::run));
        c.get().setPacketHandled(true);
    }

    private static void onAction(Action m, Supplier<NetworkEvent.Context> c) {
        c.get().enqueueWork(() -> {
            ServerPlayer p = c.get().getSender();
            if (p == null) return;
            BendingData d = BendingData.get(p);
            Element el = d.element();
            switch (m.type) {
                case 0 -> Abilities.press(p, m.value == 1);
                case 1, 2 -> {
                    if (el == null) return;
                    Abilities.stopChannel(p);
                    int size = Ability.of(el).size();
                    d.setSelected(Math.floorMod(m.type == 1 ? d.selected() + m.value : m.value, size));
                    sync(p, false);
                }
                case 3 -> {
                    Element chosen = Element.byId(m.value);
                    if (chosen == null || !d.canChoose()) return;
                    Abilities.stopChannel(p);
                    Abilities.endWalk(p);
                    State.clear(p);
                    d.setElement(chosen);
                    d.setChoose(false);
                    sync(p, false);
                }
                case 4 -> ServerEvents.doubleJump(p);
                default -> {}
            }
        });
        c.get().setPacketHandled(true);
    }

    public static void send(int type, int value) { CH.sendToServer(new Action(type, value)); }

    public static void sync(ServerPlayer p, boolean open) {
        BendingData d = BendingData.get(p);
        Element el = d.element();
        List<Ability> list = el == null ? List.of() : Ability.of(el);
        long now = p.level().getGameTime();
        CH.send(PacketDistributor.PLAYER.with(() -> p), new Sync(el == null ? -1 : el.ordinal(), d.chi(), d.selected(),
                list.stream().mapToInt(d::xp).toArray(),
                list.stream().mapToInt(a -> d.cooldownLeft(a, now)).toArray(), open));
    }

    public static void animate(ServerPlayer p, int anim, int duration) {
        CH.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), new Anim(p.getId(), anim, duration));
    }

    public static void boost(ServerPlayer p, double y) {
        CH.send(PacketDistributor.PLAYER.with(() -> p), new Boost(y));
    }
}
