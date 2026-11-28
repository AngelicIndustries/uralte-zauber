package industries.angelic.uraltezauber.mixins.early;

import net.minecraft.entity.EntityLivingBase;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

import industries.angelic.uraltezauber.common.effect.ModPotions;

/** Lets the bullet's potion supply the complete vertical motion. */
@Mixin(EntityLivingBase.class)
public abstract class MixinEntityLivingBaseBulletLevitation {

    @ModifyConstant(method = "moveEntityWithHeading", constant = @Constant(doubleValue = 0.08), require = 1)
    private double uraltezauber$disableGravityWhileBulletLevitating(double gravity) {
        EntityLivingBase living = (EntityLivingBase) (Object) this;
        return ModPotions.bulletLevitation != null && living.isPotionActive(ModPotions.bulletLevitation) ? 0 : gravity;
    }
}
