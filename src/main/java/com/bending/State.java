package com.bending;

import net.minecraft.world.entity.player.Player;
import java.util.*;

/** Efectos temporales del servidor (no se guardan). */
public final class State {
    private static final Map<UUID, State> ALL = new HashMap<>();
    public int shield, noFall, walk;
    public boolean jumped;

    public static State get(Player p) { return ALL.computeIfAbsent(p.getUUID(), k -> new State()); }
    public static void clear(Player p) { ALL.remove(p.getUUID()); }
}
