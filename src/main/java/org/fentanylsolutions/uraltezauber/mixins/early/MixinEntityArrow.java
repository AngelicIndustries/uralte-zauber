package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.util.DamageSource;

import org.fentanylsolutions.uraltezauber.common.entity.EntitySkeletonMinionArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Redirects only Uralte Zauber minion arrows through protected spell damage. */
@Mixin(EntityArrow.class)
public abstract class MixinEntityArrow {

    @Redirect(
        method = "onUpdate",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/Entity;attackEntityFrom(Lnet/minecraft/util/DamageSource;F)Z"),
        require = 1)
    private boolean uraltezauber$attackProtectedTarget(Entity target, DamageSource originalSource, float amount) {
        Object arrow = this;
        if (arrow instanceof EntitySkeletonMinionArrow protectedArrow) {
            return protectedArrow.attackProtected(target, amount);
        }
        return target.attackEntityFrom(originalSource, amount);
    }
}
