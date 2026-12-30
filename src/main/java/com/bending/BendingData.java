package com.bending;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

/** Se guarda en PlayerPersisted: Forge lo conserva al morir y al cambiar de dimension. */
public final class BendingData {
    public static final float MAX_CHI = 100;
    private final CompoundTag tag;

    private BendingData(CompoundTag tag) { this.tag = tag; }

    public static BendingData get(Player p) {
        CompoundTag root = p.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG)) root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        CompoundTag persisted = root.getCompound(Player.PERSISTED_NBT_TAG);
        if (!persisted.contains("bending")) {
            CompoundTag t = new CompoundTag();
            t.putInt("element", -1);
            t.putFloat("chi", MAX_CHI);
            persisted.put("bending", t);
        }
        return new BendingData(persisted.getCompound("bending"));
    }

    public Element element() { return Element.byId(tag.getInt("element")); }
    public void setElement(Element e) { tag.putInt("element", e.ordinal()); tag.putInt("selected", 0); }
    public float chi() { return tag.getFloat("chi"); }
    public void setChi(float v) { tag.putFloat("chi", Math.max(0, Math.min(MAX_CHI, v))); }
    public int selected() { return tag.getInt("selected"); }
    public void setSelected(int i) { tag.putInt("selected", i); }
    public boolean canChoose() { return element() == null || tag.getBoolean("choose"); }
    public void setChoose(boolean b) { tag.putBoolean("choose", b); }

    public boolean walkGranted() { return tag.getBoolean("walk"); }
    public void setWalkGranted(boolean b) { tag.putBoolean("walk", b); }

    public int xp(Ability a) { return tag.getInt("xp_" + a.name()); }
    public void addXp(Ability a, int n) { tag.putInt("xp_" + a.name(), xp(a) + n); }
    public int totalXp(Element e) { return Ability.of(e).stream().mapToInt(this::xp).sum(); }
    public boolean unlocked(Ability a) { return totalXp(a.element) >= a.unlock; }

    public long readyAt(Ability a) { return tag.getLong("cd_" + a.name()); }
    public void setReadyAt(Ability a, long t) { tag.putLong("cd_" + a.name(), t); }
    public int cooldownLeft(Ability a, long now) {
        long left = readyAt(a) - now;
        return left > 0 && left <= a.cooldown ? (int) left : 0;
    }
}
