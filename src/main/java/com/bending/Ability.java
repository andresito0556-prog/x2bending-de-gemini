package com.bending;

import java.util.Arrays;
import java.util.List;

/** cost: chi (por tick si es canalizada). cooldown en ticks. unlock: XP total del elemento. */
public enum Ability {
    FIREBALL(Element.FIRE, 15, 20, 0), FLAMETHROWER(Element.FIRE, 1, 40, 25),
    FIRE_DRAGON(Element.FIRE, 45, 240, 75), FIRE_RING(Element.FIRE, 40, 200, 160),
    WATER_WHIP(Element.WATER, 12, 20, 0), ICE_SPIKE(Element.WATER, 15, 25, 25),
    WATER_DRAGON(Element.WATER, 45, 240, 75), WATER_SHIELD(Element.WATER, 30, 300, 160),
    BOULDER(Element.EARTH, 18, 30, 0), EARTH_WALL(Element.EARTH, 25, 120, 25),
    SEISMIC_SLAM(Element.EARTH, 35, 180, 75), EARTH_ERUPTION(Element.EARTH, 40, 220, 160),
    AIR_GUST(Element.AIR, 10, 20, 0), AIR_WALK(Element.AIR, 30, 400, 25),
    TORNADO(Element.AIR, 45, 240, 90), WIND_SLASH(Element.AIR, 20, 30, 160);

    public final Element element;
    public final int cost, cooldown, unlock;
    Ability(Element element, int cost, int cooldown, int unlock) {
        this.element = element; this.cost = cost; this.cooldown = cooldown; this.unlock = unlock;
    }
    public String key() { return "ability.bending." + name().toLowerCase(java.util.Locale.ROOT); }
    public static List<Ability> of(Element e) { return Arrays.stream(values()).filter(a -> a.element == e).toList(); }

    private static final int[] LEVELS = {0, 20, 50, 100, 180};
    public static int level(int xp) {
        int l = 1;
        for (int i = 1; i < LEVELS.length; i++) if (xp >= LEVELS[i]) l = i + 1;
        return l;
    }
}
