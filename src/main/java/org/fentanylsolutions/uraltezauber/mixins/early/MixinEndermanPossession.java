package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.world.GameRules;

import org.fentanylsolutions.uraltezauber.common.spell.Possession;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

@Mixin(EntityEnderman.class)
public abstract class MixinEndermanPossession {

    @WrapOperation(
        method = "onLivingUpdate",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/GameRules;getGameRuleBooleanValue(Ljava/lang/String;)Z"))
    private boolean uraltezauber$manualProtectedBlockHandling(GameRules rules, String key,
        Operation<Boolean> original) {
        return !("mobGriefing".equals(key) && Possession.controller((EntityEnderman) (Object) this) != null)
            && original.call(rules, key);
    }

    @WrapOperation(
        method = "onLivingUpdate",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/monster/EntityEnderman;teleportRandomly()Z"))
    private boolean uraltezauber$noSpontaneousControlTeleport(EntityEnderman body, Operation<Boolean> original) {
        return Possession.controller(body) == null && original.call(body);
    }
}
