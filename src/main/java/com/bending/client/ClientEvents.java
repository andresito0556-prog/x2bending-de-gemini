package com.bending.client;

import com.bending.*;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = Bending.ID, value = Dist.CLIENT)
public final class ClientEvents {
    static final KeyMapping CAST = key("cast", GLFW.GLFW_KEY_R);
    static final KeyMapping NEXT = key("next", GLFW.GLFW_KEY_C);
    static final KeyMapping PREV = key("prev", GLFW.GLFW_KEY_V);
    static final KeyMapping TREE = key("tree", GLFW.GLFW_KEY_K);
    private static boolean casting, jumpWasDown, airborne;

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.bending." + name, InputConstants.Type.KEYSYM, code, "key.categories.bending");
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.isPaused()) return;
        if (ClientState.openSelect && mc.screen == null) {
            ClientState.openSelect = false;
            mc.setScreen(new ElementScreen());
        }
        for (int i = 0; i < ClientState.cooldown.length; i++)
            if (ClientState.cooldown[i] > 0) ClientState.cooldown[i]--;

        boolean down = CAST.isDown() && mc.screen == null;
        if (down != casting) { casting = down; Network.send(0, down ? 1 : 0); }
        while (NEXT.consumeClick()) Network.send(1, 1);
        while (PREV.consumeClick()) Network.send(1, -1);
        while (TREE.consumeClick()) if (ClientState.element != null) mc.setScreen(new MasteryScreen());

        boolean walking = airWalk(mc, p);

        boolean jump = mc.options.keyJump.isDown() && mc.screen == null;
        // solo cuenta si ya estaba en el aire: asi el primer salto no gasta el doble
        if (!walking && ClientState.element == Element.AIR && jump && !jumpWasDown && airborne && !p.onGround()
                && !p.isInWater() && !p.getAbilities().flying) Network.send(4, 0);
        jumpWasDown = jump;
        airborne = !p.onGround();
    }

    /** El movimiento del jugador lo manda el cliente. Saltar sube, agacharse baja. */
    private static boolean airWalk(Minecraft mc, LocalPlayer p) {
        Integer end = ClientState.WALKERS.get(p.getId());
        if (end == null) return false;
        if (p.tickCount >= end) { ClientState.WALKERS.remove(p.getId()); return false; }
        p.getAbilities().flying = false;
        boolean free = mc.screen == null;
        boolean up = free && mc.options.keyJump.isDown();
        boolean down = free && mc.options.keyShift.isDown();
        boolean lifting = ClientState.walkAge++ < 6;
        if (p.onGround() && !up && !lifting) return true;
        double y = up || lifting ? 0.22 : down ? -0.22 : 0;
        float forward = free ? p.input.forwardImpulse : 0, left = free ? p.input.leftImpulse : 0;
        double speed = p.isSprinting() ? 0.3 : 0.2;
        float yaw = p.getYRot() * Mth.DEG_TO_RAD;
        double x = (left * Mth.cos(yaw) - forward * Mth.sin(yaw)) * speed;
        double z = (forward * Mth.cos(yaw) + left * Mth.sin(yaw)) * speed;
        p.setDeltaMovement(x, y, z);
        return true;
    }

    @SubscribeEvent
    public static void hand(RenderHandEvent e) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return;
        ClientState.Playing a = ClientState.ANIMS.get(p.getId());
        if (a == null) return;
        float t = (p.tickCount + e.getPartialTick() - a.start()) / a.duration();
        if (t < 0 || t > 1) return;
        float s = (float) Math.sin(t * Math.PI);
        float side = e.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND ? 1 : -1;
        float up = a.anim() == 3 || a.anim() == 8 ? 0.35f : 0.08f;
        e.getPoseStack().translate(-side * 0.2f * s, up * s, -0.35f * s);
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut e) {
        ClientState.reset();
        casting = false;
    }
}
