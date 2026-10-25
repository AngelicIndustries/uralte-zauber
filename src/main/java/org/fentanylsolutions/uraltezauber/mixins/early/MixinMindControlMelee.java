package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.ai.EntityAIAttackOnCollide;

import org.fentanylsolutions.uraltezauber.common.effect.MindControlEffectHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

/** Zombies and EFR husks restrict their native melee tasks to players/villagers even after retargeting. */
@Mixin(EntityAIAttackOnCollide.class)
public abstract class MixinMindControlMelee {

    @Shadow
    private EntityCreature attacker;

    @ModifyExpressionValue(
        method = "shouldExecute",
        at = @At(value = "INVOKE", target = "Ljava/lang/Class;isAssignableFrom(Ljava/lang/Class;)Z", remap = false))
    private boolean uraltezauber$allowControlledEnemy(boolean original) {
        // Keep the mob's real navigation, attack cadence and attackEntityAsMob implementation.
        // Only the species restriction changes, and only for an active, valid controlled target.
        return original || MindControlEffectHandler.canUseNativeMeleeTarget(attacker);
    }
}
