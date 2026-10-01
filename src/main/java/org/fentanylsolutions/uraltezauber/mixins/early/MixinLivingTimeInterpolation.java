package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.entity.EntityLivingBase;

import org.fentanylsolutions.uraltezauber.common.spell.TimeDilation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** RenderManager already spreads slowed movement over real frames; don't add eighteen ticks of network lag. */
@Mixin(EntityLivingBase.class)
public abstract class MixinLivingTimeInterpolation {

    @ModifyVariable(method = "setPositionAndRotation2", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int uraltezauber$scaleNetworkInterpolation(int increments) {
        int interval = TimeDilation.interval((EntityLivingBase) (Object) this);
        return interval <= 1 ? increments : Math.max(1, (int) Math.ceil(increments / (double) interval));
    }
}
