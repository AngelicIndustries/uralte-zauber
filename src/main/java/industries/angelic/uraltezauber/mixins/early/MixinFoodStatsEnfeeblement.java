package industries.angelic.uraltezauber.mixins.early;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.FoodStats;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import industries.angelic.uraltezauber.common.effect.ModPotions;

/**
 * Suppresses only food-based regeneration, preserving healing spells and starvation. Priority 1001 so the wrap also
 * applies inside AppleCore's overwritten onUpdate (Mixin only injects into methods merged at a lower priority).
 */
@Mixin(value = FoodStats.class, priority = 1001)
public abstract class MixinFoodStatsEnfeeblement {

    @WrapOperation(
        method = "onUpdate",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/EntityPlayer;shouldHeal()Z"))
    private boolean uraltezauber$canNaturallyRegenerate(EntityPlayer player, Operation<Boolean> original) {
        return (ModPotions.curseOfEnfeeblement == null || !player.isPotionActive(ModPotions.curseOfEnfeeblement))
            && original.call(player);
    }
}
