package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;

import org.fentanylsolutions.uraltezauber.client.render.WandCastingAnimations;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Applies casting poses after vanilla and Backhand have calculated their arm rotations. */
@Mixin(ModelBiped.class)
public abstract class MixinModelBipedCastingPose {

    @Inject(method = "setRotationAngles", at = @At("RETURN"))
    private void uraltezauber$applyCastingPose(float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch, float scale, Entity entity, CallbackInfo callback) {
        if (entity instanceof EntityPlayer player) {
            WandCastingAnimations.applyThirdPerson((ModelBiped) (Object) this, player, ageInTicks);
            org.fentanylsolutions.uraltezauber.client.render.PossessionPose
                .apply((ModelBiped) (Object) this, player, ageInTicks);
        }
    }
}
