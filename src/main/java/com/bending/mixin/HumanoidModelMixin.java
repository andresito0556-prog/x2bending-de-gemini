package com.bending.mixin;

import com.bending.client.Poses;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void bending$pose(LivingEntity entity, float swing, float swingAmount, float age,
                              float headYaw, float headPitch, CallbackInfo ci) {
        Poses.apply((HumanoidModel<?>) (Object) this, entity, age);
    }
}
