package com.bending.entity;

import com.bending.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraftforge.network.NetworkHooks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public class TornadoEntity extends Entity {
    private UUID owner;
    private Vec3 drift = Vec3.ZERO;
    private float power = 1;

    public TornadoEntity(EntityType<? extends TornadoEntity> type, Level level) { super(type, level); }

    public void setup(UUID owner, Vec3 drift, float power) {
        this.owner = owner; this.drift = drift; this.power = power;
    }

    @Override protected void defineSynchedData() {}

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            for (int i = 0; i < 18; i++) {
                double h = i * 0.25, a = tickCount * 0.6 + i * 1.3, r = 0.3 + h * 0.35;
                level().addParticle(Bending.P_AIR.get(), getX() + Math.cos(a) * r, getY() + h,
                        getZ() + Math.sin(a) * r, -Math.sin(a) * 0.1, 0.03, Math.cos(a) * 0.1);
            }
            return;
        }
        ServerLevel level = (ServerLevel) level();
        if (tickCount > 100 || owner == null) { discard(); return; }
        move(MoverType.SELF, drift);
        Entity caster = level.getPlayerByUUID(owner);
        if (caster == null) { discard(); return; }
        for (LivingEntity t : Abilities.around(level, caster, position().add(0, 1, 0), 3)) {
            Vec3 in = new Vec3(getX() - t.getX(), 0, getZ() - t.getZ()).normalize();
            Vec3 spin = new Vec3(-in.z, 0, in.x);
            double lift = t.getY() < getY() + 3.5 ? 0.22 : 0;
            t.setDeltaMovement(spin.scale(0.45).add(in.scale(0.2)).add(0, lift, 0));
            t.hurtMarked = true;
            t.fallDistance = 0;
            if (tickCount % 20 == 0) t.hurt(level.damageSources().indirectMagic(this, caster), 2 * power);
        }
        if (tickCount % 15 == 0) Abilities.sound(level, position(), Element.AIR, false);
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
