package com.bending.client;

import com.bending.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = Bending.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ClientSetup {
    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent e) {
        e.register(ClientEvents.CAST);
        e.register(ClientEvents.NEXT);
        e.register(ClientEvents.PREV);
        e.register(ClientEvents.TREE);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(Bending.PROJECTILE.get(), ProjectileRenderer::new);
        e.registerEntityRenderer(Bending.TORNADO.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
    }

    @SubscribeEvent
    public static void particles(RegisterParticleProvidersEvent e) {
        // sprites, gravedad, vida, tamano
        e.registerSpriteSet(Bending.P_FIRE.get(), s -> new BendingParticle.Provider(s, -0.04f, 18, 0.18f));
        e.registerSpriteSet(Bending.P_WATER.get(), s -> new BendingParticle.Provider(s, 0.15f, 14, 0.14f));
        e.registerSpriteSet(Bending.P_ICE.get(), s -> new BendingParticle.Provider(s, 0.08f, 16, 0.13f));
        e.registerSpriteSet(Bending.P_STONE.get(), s -> new BendingParticle.Provider(s, 0.8f, 20, 0.15f));
        e.registerSpriteSet(Bending.P_AIR.get(), s -> new BendingParticle.Provider(s, 0f, 10, 0.22f));
    }

    @SubscribeEvent
    public static void overlay(RegisterGuiOverlaysEvent e) {
        e.registerAboveAll("chi", ClientSetup::hud);
    }

    private static void hud(ForgeGui gui, GuiGraphics g, float partial, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        Element el = ClientState.element;
        if (el == null || mc.options.hideGui || mc.player == null || mc.player.isSpectator()) return;
        List<Ability> list = Ability.of(el);
        int x = 8, y = height - 52;
        int i = Math.floorMod(ClientState.selected, list.size());
        Ability a = list.get(i);

        g.fill(x - 3, y - 3, x + 125, y + 44, 0x90000000);
        g.drawString(mc.font, Component.translatable(a.key()), x, y, el.color);
        g.fill(x, y + 11, x + 120, y + 18, 0xFF222222);
        g.fill(x, y + 11, x + (int) (120 * ClientState.chi / BendingData.MAX_CHI), y + 18, el.color);
        g.drawString(mc.font, "Chi " + (int) ClientState.chi, x, y + 20, 0xFFFFFFFF);

        int total = 0;
        for (int v : ClientState.xp) total += v;
        for (int k = 0; k < list.size(); k++) {
            int bx = x + k * 14;
            boolean open = total >= list.get(k).unlock;
            if (k == i) g.fill(bx - 1, y + 30, bx + 12, y + 43, 0xFFFFFFFF);
            g.fill(bx, y + 31, bx + 11, y + 42, open ? el.color : 0xFF555555);
            int cd = k < ClientState.cooldown.length ? ClientState.cooldown[k] : 0;
            if (cd > 0) g.fill(bx, y + 42 - Math.max(1, 11 * cd / list.get(k).cooldown), bx + 11, y + 42, 0xC0000000);
        }
    }
}
