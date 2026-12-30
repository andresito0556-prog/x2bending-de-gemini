package com.bending;

public enum Element {
    FIRE(0xFFFF6A1F), WATER(0xFF2EA8FF), EARTH(0xFF8FBF4A), AIR(0xFFD8F6FF);
    public final int color;
    Element(int color) { this.color = color; }
    public String id() { return name().toLowerCase(java.util.Locale.ROOT); }
    public static Element byId(int i) { return i >= 0 && i < values().length ? values()[i] : null; }
}
