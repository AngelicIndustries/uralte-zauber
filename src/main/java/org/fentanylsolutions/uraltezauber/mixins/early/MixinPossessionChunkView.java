package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.management.PlayerManager;

import org.fentanylsolutions.uraltezauber.common.spell.Possession;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

// Hodgepodge overwrites updatePlayerPertinentChunks at priority 1000. FIELD injections into that merged method
// must have higher priority; all overwrites are merged before injection preparation, so we still wrap its body.
@Mixin(value = PlayerManager.class, priority = 1100)
public abstract class MixinPossessionChunkView {

    @WrapOperation(
        method = { "addPlayer", "filterChunkLoadQueue", "updatePlayerPertinentChunks", "func_152622_a" },
        at = @At(value = "FIELD", target = "Lnet/minecraft/entity/player/EntityPlayerMP;posX:D", opcode = 180))
    private double uraltezauber$viewX(EntityPlayerMP player, Operation<Double> original) {
        var body = Possession.body(player);
        return body == null ? original.call(player) : body.posX;
    }

    @WrapOperation(
        method = { "addPlayer", "filterChunkLoadQueue", "updatePlayerPertinentChunks", "func_152622_a" },
        at = @At(value = "FIELD", target = "Lnet/minecraft/entity/player/EntityPlayerMP;posZ:D", opcode = 180))
    private double uraltezauber$viewZ(EntityPlayerMP player, Operation<Double> original) {
        var body = Possession.body(player);
        return body == null ? original.call(player) : body.posZ;
    }
}
