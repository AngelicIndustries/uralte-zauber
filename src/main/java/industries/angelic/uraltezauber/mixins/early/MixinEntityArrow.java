package industries.angelic.uraltezauber.mixins.early;

import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.util.DamageSource;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import industries.angelic.uraltezauber.common.entity.EntityConjuredArrow;
import industries.angelic.uraltezauber.common.entity.EntityRainArrow;
import industries.angelic.uraltezauber.common.entity.EntitySkeletonMinionArrow;

/** Redirects only Uralte Zauber minion arrows through protected spell damage. */
@Mixin(EntityArrow.class)
public abstract class MixinEntityArrow {

    @Shadow
    private int ticksInGround;

    @WrapOperation(
        method = "onUpdate",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/Entity;attackEntityFrom(Lnet/minecraft/util/DamageSource;F)Z"),
        require = 1)
    private boolean uraltezauber$attackProtectedTarget(Entity target, DamageSource originalSource, float amount,
        Operation<Boolean> original) {
        Object arrow = this;
        if (arrow instanceof EntitySkeletonMinionArrow protectedArrow) {
            return protectedArrow.attackProtected(target, amount);
        }
        return original.call(target, originalSource, amount);
    }

    @Inject(method = "onUpdate", at = @At("TAIL"))
    private void uraltezauber$expireLandedArrow(CallbackInfo callback) {
        Object arrow = this;
        if (arrow instanceof EntityConjuredArrow conjured && EntityConjuredArrow.shouldExpireInGround(ticksInGround)) {
            conjured.setDead();
        } else if (arrow instanceof EntityRainArrow rain && rain.shouldExpireInGround(ticksInGround)) {
            rain.setDead();
        }
    }
}
