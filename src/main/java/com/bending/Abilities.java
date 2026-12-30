package com.bending;

import com.bending.entity.BendingProjectile;
import com.bending.entity.TornadoEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Toda la logica corre en el servidor: el cliente solo pide lanzar. */
public final class Abilities {
    private static final Map<UUID, Integer> CHANNELING = new HashMap<>();

    public static boolean canHit(Entity caster, Entity e) {
        if (!(e instanceof LivingEntity l) || e == caster || !l.isAlive() || e.isSpectator()) return false;
        if (caster == null) return true;
        if (caster.isAlliedTo(e)) return false;
        if (e instanceof OwnableEntity pet && caster.getUUID().equals(pet.getOwnerUUID())) return false;
        return !(caster instanceof Player a && e instanceof Player b) || a.canHarmPlayer(b);
    }

    public static List<LivingEntity> around(ServerLevel level, Entity caster, Vec3 c, double r) {
        return level.getEntitiesOfClass(LivingEntity.class,
                new net.minecraft.world.phys.AABB(c, c).inflate(r),
                e -> canHit(caster, e) && e.position().distanceTo(c) <= r + 1);
    }

    public static void fx(ServerLevel l, ParticleOptions p, Vec3 at, int count, double spread, double speed) {
        l.sendParticles(p, at.x, at.y, at.z, count, spread, spread, spread, speed);
    }

    public static void sound(ServerLevel l, Vec3 at, Element e, boolean hit) {
        l.playSound(null, at.x, at.y, at.z, hit ? Bending.hitSound(e) : Bending.castSound(e),
                SoundSource.PLAYERS, 1f, 0.9f + l.random.nextFloat() * 0.2f);
    }

    public static void push(Entity e, Vec3 v) {
        e.push(v.x, v.y, v.z);
        e.hurtMarked = true;
    }

    private static void hurt(ServerPlayer p, LivingEntity t, float amount) {
        t.hurt(p.damageSources().indirectMagic(p, p), amount);
    }

    private static float power(BendingData d, Ability a) { return 1f + 0.15f * (Ability.level(d.xp(a)) - 1); }

    public static void press(ServerPlayer p, boolean down) {
        if (!down) { stopChannel(p); return; }
        BendingData d = BendingData.get(p);
        Element el = d.element();
        if (el == null || p.isSpectator() || !p.isAlive()) return;
        List<Ability> list = Ability.of(el);
        Ability a = list.get(Math.floorMod(d.selected(), list.size()));
        ServerLevel level = p.serverLevel();
        long now = level.getGameTime();
        if (!d.unlocked(a)) { msg(p, "message.bending.locked"); return; }
        if (d.cooldownLeft(a, now) > 0 || CHANNELING.containsKey(p.getUUID())) return;
        if (d.chi() < a.cost) { msg(p, "message.bending.no_chi"); return; }
        if (el == Element.WATER && !useWater(p)) { msg(p, "message.bending.no_water"); return; }

        sound(level, p.position(), el, false);
        if (a == Ability.FLAMETHROWER) {
            CHANNELING.put(p.getUUID(), 0);
            Network.animate(p, 2, 100);
            return;
        }
        if (!cast(p, level, d, a, power(d, a))) return;
        d.setChi(d.chi() - a.cost);
        reward(p, d, a, 3);
        startCooldown(d, a, now);
        Network.sync(p, false);
    }

    private static void startCooldown(BendingData d, Ability a, long now) {
        int cd = (int) (a.cooldown * (1f - 0.1f * (Ability.level(d.xp(a)) - 1)));
        d.setReadyAt(a, now + cd);
    }

    private static void reward(ServerPlayer p, BendingData d, Ability a, int xp) {
        int before = Ability.level(d.xp(a));
        d.addXp(a, xp);
        if (Ability.level(d.xp(a)) > before)
            p.displayClientMessage(Component.translatable("message.bending.level_up",
                    Component.translatable(a.key()), Ability.level(d.xp(a))), true);
    }

    private static void msg(ServerPlayer p, String key) {
        p.displayClientMessage(Component.translatable(key), true);
    }

    private static boolean useWater(ServerPlayer p) {
        if (p.isInWaterRainOrBubble()) return true;
        BlockPos c = p.blockPosition();
        for (BlockPos b : BlockPos.betweenClosed(c.offset(-4, -2, -4), c.offset(4, 2, 4)))
            if (p.level().getFluidState(b).is(FluidTags.WATER)) return true;
        for (ItemStack s : p.getInventory().items) if (drain(p, s)) return true;
        for (ItemStack s : p.getInventory().offhand) if (drain(p, s)) return true;
        return false;
    }

    private static boolean drain(ServerPlayer p, ItemStack s) {
        if (!s.is(Bending.POUCH.get()) || s.getDamageValue() >= s.getMaxDamage() - 1) return false;
        if (!p.getAbilities().instabuild) s.setDamageValue(s.getDamageValue() + 1);
        return true;
    }

    private static boolean cast(ServerPlayer p, ServerLevel level, BendingData d, Ability a, float pow) {
        Vec3 look = p.getLookAngle();
        Vec3 eye = p.getEyePosition();
        Vec3 flat = new Vec3(look.x, 0, look.z).normalize();
        UUID id = p.getUUID();
        switch (a) {
            case FIREBALL -> { shoot(p, BendingProjectile.FIRE, pow, 1.6f); Network.animate(p, 1, 10); }
            case ICE_SPIKE -> { shoot(p, BendingProjectile.ICE, pow, 2.2f); Network.animate(p, 1, 10); }
            case BOULDER -> { shoot(p, BendingProjectile.ROCK, pow, 1.3f); Network.animate(p, 3, 14); }
            case FIRE_DRAGON -> { shoot(p, BendingProjectile.FIRE_DRAGON, pow, 0.9f); Network.animate(p, 11, 26); }
            case FIRE_RING -> {
                for (int r = 2; r <= 6; r += 2)
                    for (int i = 0; i < r * 12; i++) {
                        double ang = i * Math.PI * 2 / (r * 12);
                        fx(level, Bending.P_FIRE.get(), p.position().add(Math.cos(ang) * r, 0.3, Math.sin(ang) * r), 3, 0.15, 0.03);
                    }
                for (LivingEntity t : around(level, p, p.position(), 6)) {
                    hurt(p, t, 8 * pow);
                    t.setSecondsOnFire(6);
                    push(t, t.position().subtract(p.position()).normalize().scale(0.8).add(0, 0.3, 0));
                }
                TempBlocks.light(level, p.blockPosition().above(), 20);
                Network.animate(p, 5, 18);
            }
            case WATER_WHIP -> {
                Vec3 side = flat.cross(new Vec3(0, 1, 0));
                Set<LivingEntity> hit = new HashSet<>();
                for (double s = 1; s <= 10; s += 0.25) {
                    Vec3 at = eye.add(look.scale(s)).add(side.scale(Math.sin(s * 0.9) * 0.5)).add(0, -0.3, 0);
                    if (!level.getBlockState(BlockPos.containing(at)).getCollisionShape(level, BlockPos.containing(at)).isEmpty()) break;
                    fx(level, Bending.P_WATER.get(), at, 4, 0.08, 0.01);
                    hit.addAll(around(level, p, at.add(0, -0.8, 0), 0.8));
                }
                for (LivingEntity t : hit) {
                    hurt(p, t, 5 * pow);
                    // agachado = atraer
                    push(t, look.scale(p.isShiftKeyDown() ? -1.3 : 1.3).add(0, 0.3, 0));
                    sound(level, t.position(), Element.WATER, true);
                }
                Network.animate(p, 6, 14);
            }
            case WATER_DRAGON -> { shoot(p, BendingProjectile.WATER_DRAGON, pow, 0.9f); Network.animate(p, 11, 26); }
            case WATER_SHIELD -> { State.get(p).shield = (int) (120 * pow); Network.animate(p, 7, 20); }
            case EARTH_WALL -> {
                Vec3 center = p.position().add(flat.scale(3));
                Vec3 side = flat.cross(new Vec3(0, 1, 0));
                for (int w = -2; w <= 2; w++) {
                    BlockPos base = BlockPos.containing(center.add(side.scale(w)));
                    for (int i = 0; i < 3 && level.getBlockState(base.below()).isAir(); i++) base = base.below();
                    for (int h = 0; h < 3; h++) TempBlocks.wall(level, base.above(h), h * 3, (int) (160 * pow));
                    fx(level, Bending.P_STONE.get(), Vec3.atCenterOf(base), 15, 0.4, 0.15);
                }
                Network.animate(p, 3, 18);
            }
            case SEISMIC_SLAM -> {
                if (!p.onGround()) return false;
                for (int r = 1; r <= 7; r++)
                    for (int i = 0; i < r * 8; i++) {
                        double ang = i * Math.PI * 2 / (r * 8);
                        fx(level, Bending.P_STONE.get(), p.position().add(Math.cos(ang) * r, 0.2, Math.sin(ang) * r), 2, 0.2, 0.2);
                    }
                for (LivingEntity t : around(level, p, p.position(), 7)) {
                    hurt(p, t, 7 * pow);
                    push(t, new Vec3(0, 0.9, 0));
                }
                sound(level, p.position(), Element.EARTH, true);
                Network.animate(p, 8, 18);
            }
            case EARTH_ERUPTION -> {
                if (!p.onGround()) return false;
                Vec3 origin = p.position();
                for (int i = 2; i <= 12; i++) {
                    Vec3 at = origin.add(flat.scale(i));
                    later(level, i * 2, () -> spike(p, level, at, pow));
                }
                Network.animate(p, 12, 26);
            }
            case AIR_GUST -> {
                Set<LivingEntity> hit = new HashSet<>();
                for (double s = 1; s <= 8; s += 0.6) {
                    Vec3 at = eye.add(look.scale(s));
                    fx(level, Bending.P_AIR.get(), at, 10, s * 0.12, 0.08);
                    hit.addAll(around(level, p, at.add(0, -0.8, 0), 0.6 + s * 0.15));
                }
                for (LivingEntity t : hit) {
                    hurt(p, t, 2 * pow);
                    push(t, look.scale(2.2 * pow).add(0, 0.45, 0));
                }
                Network.animate(p, 1, 10);
            }
            case AIR_WALK -> {
                if (p.isPassenger() || p.isFallFlying() || p.getAbilities().flying) return false;
                startWalk(p, (int) (200 * pow));
            }
            case WIND_SLASH -> { shoot(p, BendingProjectile.SLASH, pow, 2.6f); Network.animate(p, 13, 10); }
            case TORNADO -> {
                HitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(6)),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
                TornadoEntity t = new TornadoEntity(Bending.TORNADO.get(), level);
                Vec3 at = hit.getLocation();
                t.setPos(at.x, p.getY(), at.z);
                t.setup(id, flat.scale(0.18), pow);
                level.addFreshEntity(t);
                Network.animate(p, 5, 22);
            }
            default -> { return false; }
        }
        return true;
    }

    private record Task(ServerLevel level, long time, Runnable run) {}
    private static final List<Task> TASKS = new ArrayList<>();

    private static void later(ServerLevel level, int delay, Runnable run) {
        TASKS.add(new Task(level, level.getGameTime() + delay, run));
    }

    public static void tickTasks(ServerLevel level) {
        List<Task> due = TASKS.stream().filter(t -> t.level == level && level.getGameTime() >= t.time).toList();
        TASKS.removeAll(due);
        due.forEach(t -> t.run.run());
    }

    public static void clearTasks() { TASKS.clear(); CHANNELING.clear(); }

    private static void spike(ServerPlayer p, ServerLevel level, Vec3 at, float pow) {
        if (p.level() != level || !p.isAlive()) return;
        BlockPos base = BlockPos.containing(at);
        for (int i = 0; i < 4 && level.getBlockState(base.below()).isAir(); i++) base = base.below();
        for (int i = 0; i < 4 && !level.getBlockState(base).isAir(); i++) base = base.above();
        for (LivingEntity t : around(level, p, Vec3.atBottomCenterOf(base), 1.5)) {
            hurt(p, t, 9 * pow);
            push(t, new Vec3(0, 1.0, 0));
        }
        int height = 1 + level.random.nextInt(3);
        for (int h = 0; h < height; h++) TempBlocks.wall(level, base.above(h), h, 50);
        fx(level, Bending.P_STONE.get(), Vec3.atCenterOf(base), 30, 0.5, 0.3);
        sound(level, Vec3.atCenterOf(base), Element.EARTH, true);
    }

    public static void startWalk(ServerPlayer p, int ticks) {
        BendingData d = BendingData.get(p);
        // solo se quita despues si el permiso lo dio el mod (evita kick por "flying")
        if (!p.getAbilities().mayfly) {
            d.setWalkGranted(true);
            p.getAbilities().mayfly = true;
            p.onUpdateAbilities();
        }
        State.get(p).walk = ticks;
        Network.animate(p, 9, ticks);
    }

    public static void endWalk(ServerPlayer p) {
        BendingData d = BendingData.get(p);
        boolean active = State.get(p).walk > 0;
        State.get(p).walk = 0;
        if (d.walkGranted()) {
            d.setWalkGranted(false);
            if (!p.isCreative() && !p.isSpectator()) {
                p.getAbilities().mayfly = false;
                p.getAbilities().flying = false;
                p.onUpdateAbilities();
            }
        }
        if (active) {
            State.get(p).noFall = 100;
            p.fallDistance = 0;
            Network.animate(p, 10, 0);
        }
    }

    private static void shoot(ServerPlayer p, int kind, float pow, float speed) {
        BendingProjectile proj = new BendingProjectile(p.level(), p);
        proj.setup(kind, pow);
        Vec3 l = p.getLookAngle();
        proj.shoot(l.x, l.y, l.z, speed, 0f);
        p.level().addFreshEntity(proj);
    }

    public static void stopChannel(ServerPlayer p) {
        if (CHANNELING.remove(p.getUUID()) == null) return;
        BendingData d = BendingData.get(p);
        startCooldown(d, Ability.FLAMETHROWER, p.level().getGameTime());
        Network.animate(p, 0, 0);
        Network.sync(p, false);
    }

    public static void tickChannel(ServerPlayer p) {
        Integer t = CHANNELING.get(p.getUUID());
        if (t == null) return;
        BendingData d = BendingData.get(p);
        Ability a = Ability.FLAMETHROWER;
        if (t >= 100 || d.chi() < a.cost || d.element() != Element.FIRE || !p.isAlive() || p.isInWater()) {
            stopChannel(p);
            return;
        }
        CHANNELING.put(p.getUUID(), t + 1);
        d.setChi(d.chi() - a.cost);
        ServerLevel level = p.serverLevel();
        Vec3 look = p.getLookAngle(), eye = p.getEyePosition().add(0, -0.3, 0);
        Set<LivingEntity> hit = new HashSet<>();
        for (double s = 1; s <= 6; s += 0.7) {
            Vec3 at = eye.add(look.scale(s));
            BlockPos bp = BlockPos.containing(at);
            if (!level.getBlockState(bp).getCollisionShape(level, bp).isEmpty()) break;
            fx(level, Bending.P_FIRE.get(), at, 4, s * 0.07, 0.04);
            hit.addAll(around(level, p, at.add(0, -0.8, 0), 0.5 + s * 0.1));
        }
        if (t % 5 == 0) {
            TempBlocks.light(level, BlockPos.containing(eye.add(look.scale(2))), 8);
            sound(level, p.position(), Element.FIRE, false);
        }
        if (t % 10 == 0) {
            for (LivingEntity e : hit) { hurt(p, e, 3 * power(d, a)); e.setSecondsOnFire(4); }
            if (!hit.isEmpty()) reward(p, d, a, 2);
            else reward(p, d, a, 1);
        }
    }
}
