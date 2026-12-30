package com.bending.client;

import com.bending.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

public final class ClientState {
    public record Playing(int anim, float start, int duration) {}
    public static final Map<Integer, Playing> ANIMS = new HashMap<>();

    /** jugadores caminando en el aire: id -> tick del propio jugador en que termina */
    public static final Map<Integer, Integer> WALKERS = new HashMap<>();
    public static int walkAge;

    public static Element element;
    public static float chi;
    public static int selected;
    public static int[] xp = new int[0], cooldown = new int[0];
    public static boolean openSelect;

    public static void sync(Network.Sync s) {
        element = Element.byId(s.element());
        chi = s.chi();
        selected = s.selected();
        xp = s.xp();
        cooldown = s.cooldown();
        if (s.open()) openSelect = true;
    }

    public static void anim(Network.Anim a) {
        if (Minecraft.getInstance().level == null) return;
        Entity e = Minecraft.getInstance().level.getEntity(a.entity());
        if (e == null) return;
        if (a.anim() == 9) {
            WALKERS.put(a.entity(), e.tickCount + a.duration());
            if (e == Minecraft.getInstance().player) walkAge = 0;
        } else if (a.anim() == 10) WALKERS.remove(a.entity());
        else if (a.anim() == 0) ANIMS.remove(a.entity());
        else ANIMS.put(a.entity(), new Playing(a.anim(), e.tickCount, Math.max(1, a.duration())));
    }

    public static void boost(double y) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return;
        Vec3 v = p.getDeltaMovement();
        p.setDeltaMovement(v.x, y, v.z);
    }

    public static void reset() {
        element = null;
        openSelect = false;
        ANIMS.clear();
        WALKERS.clear();
    }
}
