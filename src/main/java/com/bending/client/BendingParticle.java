package com.bending.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.core.particles.SimpleParticleType;

public class BendingParticle extends TextureSheetParticle {
    private final float size;

    protected BendingParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz,
                              float gravity, int life, float size) {
        super(level, x, y, z);
        this.xd = dx;
        this.yd = dy;
        this.zd = dz;
        this.gravity = gravity;
        this.lifetime = life / 2 + random.nextInt(life);
        this.size = size * (0.7f + random.nextFloat() * 0.6f);
        this.quadSize = this.size;
        this.friction = 0.92f;
    }

    @Override
    public void tick() {
        super.tick();
        float left = 1f - (float) age / lifetime;
        quadSize = size * (0.4f + 0.6f * left);
        alpha = Math.min(1f, left * 2);
    }

    @Override public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }
    @Override protected int getLightColor(float partial) { return 0xF000F0; } // brillan en la oscuridad

    public record Provider(SpriteSet sprites, float gravity, int life, float size)
            implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double dx, double dy, double dz) {
            BendingParticle p = new BendingParticle(level, x, y, z, dx, dy, dz, gravity, life, size);
            p.pickSprite(sprites);
            return p;
        }
    }
}
