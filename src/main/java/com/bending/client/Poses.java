package com.bending.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/** Posturas marciales. Angulos en radianes; -1.57 = brazo al frente. */
public final class Poses {
    public static void apply(HumanoidModel<?> m, LivingEntity e, float age) {
        Integer walkEnd = ClientState.WALKERS.get(e.getId());
        if (walkEnd != null && age < walkEnd) { // flotar: brazos abiertos en equilibrio
            float bob = Mth.sin(age * 0.2f) * 0.15f;
            pose(m.rightArm, 1, -0.2f + bob, 0, 1.0f + bob);
            pose(m.leftArm, 1, -0.2f - bob, 0, -1.0f + bob);
        }
        ClientState.Playing a = ClientState.ANIMS.get(e.getId());
        if (a == null) return;
        float t = (age - a.start()) / a.duration();
        if (t < 0 || t > 1) return;
        float w = Mth.clamp(Math.min(t, 1 - t) * 5, 0, 1);        // entrada y salida suaves
        float s = Mth.sin(t * Mth.PI);                            // golpe
        float spin = Mth.sin(age * 0.6f);

        switch (a.anim()) {
            case 1 -> { // punetazo
                pose(m.rightArm, w, -1.6f, -0.1f, 0);
                pose(m.leftArm, w, 0.6f, 0.3f, -0.3f);
                stance(m, w, 0.5f, -0.45f * s);
            }
            case 2 -> { // lanzallamas: dos palmas al frente
                pose(m.rightArm, w, -1.55f + spin * 0.05f, -0.25f, 0);
                pose(m.leftArm, w, -1.55f - spin * 0.05f, 0.25f, 0);
                stance(m, w, 0.6f, 0);
            }
            case 3 -> { // levantar la tierra
                pose(m.rightArm, w, 0.4f - 3.0f * t, 0, 0.35f);
                pose(m.leftArm, w, 0.4f - 3.0f * t, 0, -0.35f);
                stance(m, w, 0.7f, 0);
            }
            case 4 -> { // impulso
                pose(m.rightArm, w, 1.3f, 0, 0.4f);
                pose(m.leftArm, w, 1.3f, 0, -0.4f);
                stance(m, w, 0.8f, 0);
            }
            case 5 -> { // giro circular
                pose(m.rightArm, w, -1.3f * s, 0, 1.6f);
                pose(m.leftArm, w, -1.3f * s, 0, -1.6f);
                stance(m, w, 0.5f, Mth.sin(t * Mth.TWO_PI) * 0.8f);
            }
            case 6 -> { // latigo
                pose(m.rightArm, w, -2.6f + 2.0f * t, -0.9f + 1.8f * t, 0);
                pose(m.leftArm, w, -0.8f, 0.6f, 0);
                stance(m, w, 0.5f, 0.6f - 1.2f * t);
            }
            case 7 -> { // forma fluida
                pose(m.rightArm, w, -1.2f + Mth.sin(t * Mth.TWO_PI) * 0.7f, -0.5f, 0.2f);
                pose(m.leftArm, w, -1.2f - Mth.sin(t * Mth.TWO_PI) * 0.7f, 0.5f, -0.2f);
                stance(m, w, 0.4f, spin * 0.15f);
            }
            case 8 -> { // golpe al suelo
                float x = t < 0.4f ? -2.9f : -0.5f;
                pose(m.rightArm, w, x, -0.2f, 0);
                pose(m.leftArm, w, x, 0.2f, 0);
                stance(m, w, 0.9f, 0);
            }
            case 11 -> { // invocar dragon: circulo con los brazos y empuje
                if (t < 0.6f) {
                    float c = t / 0.6f * Mth.TWO_PI;
                    pose(m.rightArm, w, -1.5f + Mth.sin(c) * 1.2f, -0.3f + Mth.cos(c) * 0.6f, 0.3f);
                    pose(m.leftArm, w, -1.5f - Mth.sin(c) * 1.2f, 0.3f - Mth.cos(c) * 0.6f, -0.3f);
                    stance(m, w, 0.7f, Mth.sin(c));
                } else {
                    pose(m.rightArm, w, -1.6f, -0.3f, 0);
                    pose(m.leftArm, w, -1.6f, 0.3f, 0);
                    stance(m, w, 1.0f, 0);
                }
            }
            case 12 -> { // erupcion: pisoton y levantar
                float x = t < 0.25f ? -0.3f : -0.3f - (t - 0.25f) * 3.5f;
                pose(m.rightArm, w, x, 0, 0.6f);
                pose(m.leftArm, w, x, 0, -0.6f);
                stance(m, w, 0.9f, 0);
                if (t < 0.25f) pose(m.rightLeg, w, -1.2f * Mth.sin(t * 4 * Mth.PI), 0, 0.15f);
            }
            case 13 -> { // corte en diagonal
                pose(m.rightArm, w, -2.4f + 1.9f * t, -1.2f + 2.2f * t, 0.3f);
                pose(m.leftArm, w, 0.5f, 0, -0.5f);
                stance(m, w, 0.6f, 0.9f - 1.8f * t);
            }
            default -> {}
        }
    }

    private static void pose(ModelPart p, float w, float x, float y, float z) {
        p.xRot = Mth.lerp(w, p.xRot, x);
        p.yRot = Mth.lerp(w, p.yRot, y);
        p.zRot = Mth.lerp(w, p.zRot, z);
    }

    private static void stance(HumanoidModel<?> m, float w, float legs, float twist) {
        pose(m.rightLeg, w, legs * 0.6f, 0, legs * 0.25f);
        pose(m.leftLeg, w, -legs * 0.6f, 0, -legs * 0.25f);
        m.body.yRot += twist * w * 0.3f;
    }
}
