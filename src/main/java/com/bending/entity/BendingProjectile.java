package com.bending.entity;

import com.bending.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraftforge.network.NetworkHooks;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

public class BendingProjectile extends ThrowableProjectile {
    public static final int FIRE = 0, ICE = 1, ROCK = 2, FIRE_DRAGON = 3, WATER_DRAGON = 4, SLASH = 5;
    private final java.util.Set<Integer> slashed = new java.util.HashSet<>();
    private static final EntityDataAccessor<Integer> KIND =
            SynchedEntityData.defineId(BendingProjectile.class, EntityDataSerializers.INT);
    private float power = 1;

    public BendingProjectile(EntityType<? extends BendingProjectile> type, Level level) { super(type, level); }
    public BendingProjectile(Level level, LivingEntity owner) { super(Bending.PROJECTILE.get(), owner, level); }

    public void setup(int kind, float power) { entityData.set(KIND, kind); this.power = power; }
    public int kind() { return entityData.get(KIND); }

    @Override protected void defineSynchedData() { entityData.define(KIND, FIRE); }
    @Override protected float getGravity() { return kind() == ROCK ? 0.05f : kind() >= FIRE_DRAGON ? 0f : 0.005f; }

    public boolean isDragon() { return kind() == FIRE_DRAGON || kind() == WATER_DRAGON; }

    private ParticleOptions particle() {
        return switch (kind()) {
            case FIRE, FIRE_DRAGON -> Bending.P_FIRE.get();
            case ICE -> Bending.P_ICE.get();
            case WATER_DRAGON -> Bending.P_WATER.get();
            case SLASH -> Bending.P_AIR.get();
            default -> Bending.P_STONE.get();
        };
    }

    private Element element() {
        return switch (kind()) {
            case FIRE, FIRE_DRAGON -> Element.FIRE;
            case ICE, WATER_DRAGON -> Element.WATER;
            case SLASH -> Element.AIR;
            default -> Element.EARTH;
        };
    }

    // dragones y corte atraviesan: su dano se revisa en tick()
    @Override
    protected boolean canHitEntity(Entity e) { return kind() < FIRE_DRAGON && super.canHitEntity(e); }

    @Override
    public AABB getBoundingBoxForCulling() {
        return isDragon() ? getBoundingBox().inflate(9) : super.getBoundingBoxForCulling();
    }

    private boolean absorbed(LivingEntity t) {
        return t instanceof ServerPlayer p && State.get(p).shield > 0;
    }

    private void explodeDragon(ServerLevel level, Vec3 at) {
        Entity owner = getOwner();
        for (LivingEntity t : Abilities.around(level, owner, at, 5)) {
            if (absorbed(t)) continue;
            t.hurt(level.damageSources().indirectMagic(this, owner), 14 * power);
            if (kind() == FIRE_DRAGON) t.setSecondsOnFire(7);
            else t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 2));
            Abilities.push(t, t.position().subtract(at).normalize().scale(1.2).add(0, 0.6, 0));
        }
        Abilities.fx(level, particle(), at, 350, 1.8, 0.35);
        TempBlocks.light(level, BlockPos.containing(at), 15);
        Abilities.sound(level, at, element(), true);
        Abilities.sound(level, at, element(), true);
        discard();
    }

    private void slashTick(ServerLevel level) {
        Entity owner = getOwner();
        for (LivingEntity t : Abilities.around(level, owner, position().add(0, -0.8, 0), 1.3)) {
            if (absorbed(t)) { discard(); return; }
            if (!slashed.add(t.getId())) continue;
            t.hurt(level.damageSources().indirectMagic(this, owner), 7 * power);
            Abilities.push(t, getDeltaMovement().normalize().scale(0.6).add(0, 0.2, 0));
            Abilities.sound(level, t.position(), Element.AIR, true);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (isRemoved()) return;
        if (level().isClientSide) {
            if (kind() == SLASH) {
                Vec3 side = getDeltaMovement().cross(new Vec3(0, 1, 0)).normalize();
                Vec3 back = getDeltaMovement().normalize().scale(-1);
                for (int i = -6; i <= 6; i++) {
                    Vec3 at = position().add(side.scale(i * 0.22)).add(back.scale(i * i * 0.03));
                    level().addParticle(particle(), at.x, at.y + 0.3, at.z, 0, 0, 0);
                }
            } else {
                int count = isDragon() ? 14 : 4;
                double spread = isDragon() ? 1.8 : 0.6;
                for (int i = 0; i < count; i++)
                    level().addParticle(particle(), getRandomX(spread), getRandomY(), getRandomZ(spread), 0, 0.01, 0);
            }
            return;
        }
        ServerLevel level = (ServerLevel) level();
        if (isDragon()) {
            boolean touching = !Abilities.around(level, getOwner(), position().add(0, -0.8, 0), 1.6).isEmpty();
            if (touching || tickCount > 50) { explodeDragon(level, position()); return; }
            if (tickCount % 3 == 0) TempBlocks.light(level, blockPosition(), 6);
            if (tickCount % 10 == 0) Abilities.sound(level, position(), element(), false);
        } else if (kind() == SLASH) {
            slashTick(level);
            if (tickCount > 14) discard();
        } else if (tickCount > 80 || (kind() == FIRE && isInWater())) {
            discard();
        } else if (kind() == FIRE && tickCount % 2 == 0) {
            TempBlocks.light(level, blockPosition(), 4);
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!(level() instanceof ServerLevel level) || isRemoved()) return;
        if (isDragon()) { explodeDragon(level, result.getLocation()); return; }
        if (kind() == SLASH) { Abilities.fx(level, particle(), result.getLocation(), 30, 0.5, 0.1); discard(); return; }
        Entity owner = getOwner();
        double radius = kind() == FIRE ? 2.5 : kind() == ROCK ? 2.2 : 1.2;
        for (LivingEntity t : Abilities.around(level, owner, result.getLocation().add(0, -0.5, 0), radius)) {
            float base = kind() == FIRE ? 7 : kind() == ROCK ? 9 : 5;
            t.hurt(level.damageSources().indirectMagic(this, owner), base * power);
            if (kind() == FIRE) t.setSecondsOnFire(5);
            if (kind() == ICE) t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2));
            if (kind() == ROCK) Abilities.push(t, getDeltaMovement().normalize().scale(1.0).add(0, 0.35, 0));
        }
        Abilities.fx(level, particle(), result.getLocation(), 60, 0.4, 0.2);
        Abilities.sound(level, result.getLocation(), element(), true);
        discard();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Kind", kind());
        tag.putFloat("Power", power);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setup(tag.getInt("Kind"), tag.getFloat("Power"));
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
