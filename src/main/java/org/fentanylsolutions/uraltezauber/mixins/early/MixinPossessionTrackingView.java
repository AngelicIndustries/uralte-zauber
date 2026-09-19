package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.entity.EntityTrackerEntry;
import net.minecraft.entity.player.EntityPlayerMP;

import org.fentanylsolutions.uraltezauber.common.spell.Possession;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

@Mixin(EntityTrackerEntry.class)
public abstract class MixinPossessionTrackingView {

    @WrapOperation(
        method = "tryStartWachingThis",
        at = @At(value = "FIELD", target = "Lnet/minecraft/entity/player/EntityPlayerMP;posX:D", opcode = 180))
    private double uraltezauber$viewX(EntityPlayerMP player, Operation<Double> original) {
        var body = Possession.body(player);
        return body == null ? original.call(player) : body.posX;
    }

    @WrapOperation(
        method = "tryStartWachingThis",
        at = @At(value = "FIELD", target = "Lnet/minecraft/entity/player/EntityPlayerMP;posZ:D", opcode = 180))
    private double uraltezauber$viewZ(EntityPlayerMP player, Operation<Double> original) {
        var body = Possession.body(player);
        return body == null ? original.call(player) : body.posZ;
    }
}
