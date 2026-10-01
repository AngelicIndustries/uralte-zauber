package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;

import org.fentanylsolutions.uraltezauber.common.effect.MaterialBuoyancy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The common movement primitive also covers horses, flying mobs and possession's shared physics. */
@Mixin(Entity.class)
public abstract class MixinMaterialBuoyancy {

    @ModifyVariable(method = "moveEntity", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private double uraltezauber$materialDensity(double y) {
        if ((Object) this instanceof EntityLivingBase living) {
            double adjusted = MaterialBuoyancy.movement(living, y);
            if (adjusted != y) living.motionY = adjusted;
            return adjusted;
        }
        return y;
    }
}
