package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.common.spell.Possession;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

/** Keep the normal ticking radius around remote eyes; the caster is covered by its small forced-chunk ticket. */
@Mixin(World.class)
public abstract class MixinPossessionWorld {

    @WrapOperation(
        method = "setActivePlayerChunksAndCheckLight",
        at = @At(value = "FIELD", target = "Lnet/minecraft/entity/player/EntityPlayer;posX:D", opcode = 180))
    private double uraltezauber$tickX(EntityPlayer player, Operation<Double> original) {
        var body = Possession.body(player);
        return body == null ? original.call(player) : body.posX;
    }

    @WrapOperation(
        method = "setActivePlayerChunksAndCheckLight",
        at = @At(value = "FIELD", target = "Lnet/minecraft/entity/player/EntityPlayer;posY:D", opcode = 180))
    private double uraltezauber$tickY(EntityPlayer player, Operation<Double> original) {
        var body = Possession.body(player);
        return body == null ? original.call(player) : body.posY;
    }

    @WrapOperation(
        method = "setActivePlayerChunksAndCheckLight",
        at = @At(value = "FIELD", target = "Lnet/minecraft/entity/player/EntityPlayer;posZ:D", opcode = 180))
    private double uraltezauber$tickZ(EntityPlayer player, Operation<Double> original) {
        var body = Possession.body(player);
        return body == null ? original.call(player) : body.posZ;
    }
}
