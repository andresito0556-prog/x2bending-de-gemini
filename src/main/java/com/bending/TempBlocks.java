package com.bending;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

/** Bloques temporales (muros y luces). Se guardan en el mundo para que nunca queden pegados. */
public class TempBlocks extends SavedData {
    private static final class Entry {
        long start, end; boolean light, placed;
    }
    private final Map<BlockPos, Entry> entries = new HashMap<>();

    public static TempBlocks get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TempBlocks::load, TempBlocks::new, "bending_temp_blocks");
    }

    public static void wall(ServerLevel level, BlockPos pos, int delay, int life) {
        get(level).add(level, pos, false, delay, life);
    }

    public static void light(ServerLevel level, BlockPos pos, int life) {
        get(level).add(level, pos, true, 0, life);
    }

    private void add(ServerLevel level, BlockPos pos, boolean light, int delay, int life) {
        Entry old = entries.get(pos);
        if (old != null && old.light && light) { old.end = level.getGameTime() + life; return; }
        if (old != null || !level.getBlockState(pos).isAir()) return;
        Entry e = new Entry();
        e.start = level.getGameTime() + delay;
        e.end = e.start + life;
        e.light = light;
        entries.put(pos.immutable(), e);
        if (delay == 0) place(level, pos, e);
        setDirty();
    }

    private void place(ServerLevel level, BlockPos pos, Entry e) {
        if (!level.getBlockState(pos).isAir()) return;
        BlockState state = e.light ? Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 13)
                : Bending.TEMP_STONE.get().defaultBlockState();
        level.setBlockAndUpdate(pos, state);
        e.placed = true;
        if (!e.light) level.levelEvent(2001, pos, net.minecraft.world.level.block.Block.getId(state));
    }

    public void tick(ServerLevel level) {
        if (entries.isEmpty()) return;
        long now = level.getGameTime();
        Iterator<Map.Entry<BlockPos, Entry>> it = entries.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BlockPos, Entry> me = it.next();
            BlockPos pos = me.getKey();
            Entry e = me.getValue();
            if (!level.isLoaded(pos)) continue;
            if (now >= e.end) {
                BlockState s = level.getBlockState(pos);
                if (e.placed && s.is(e.light ? Blocks.LIGHT : Bending.TEMP_STONE.get())) level.removeBlock(pos, false);
                it.remove();
                setDirty();
            } else if (!e.placed && now >= e.start) {
                place(level, pos, e);
                setDirty();
            }
        }
    }

    public static TempBlocks load(CompoundTag tag) {
        TempBlocks t = new TempBlocks();
        ListTag list = tag.getList("list", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag c = list.getCompound(i);
            Entry e = new Entry();
            e.start = c.getLong("start");
            e.end = c.getLong("end");
            e.light = c.getBoolean("light");
            e.placed = c.getBoolean("placed");
            t.entries.put(BlockPos.of(c.getLong("pos")), e);
        }
        return t;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        entries.forEach((pos, e) -> {
            CompoundTag c = new CompoundTag();
            c.putLong("pos", pos.asLong());
            c.putLong("start", e.start);
            c.putLong("end", e.end);
            c.putBoolean("light", e.light);
            c.putBoolean("placed", e.placed);
            list.add(c);
        });
        tag.put("list", list);
        return tag;
    }
}
