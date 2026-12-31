package industries.angelic.uraltezauber.mixins.early;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.management.ServerConfigurationManager;

import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import industries.angelic.uraltezauber.common.spell.Possession;

/**
 * Sounds and effects sent to the players near a point reach one steering a creature by where the creature is, not
 * where their own body was left: they hear the fight they are in.
 */
@Mixin(ServerConfigurationManager.class)
public abstract class MixinPossessionNearbyPackets {

    @WrapOperation(
        method = "sendToAllNearExcept",
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/entity/player/EntityPlayerMP;posX:D",
            opcode = Opcodes.GETFIELD))
    private double uraltezauber$hearX(EntityPlayerMP player, Operation<Double> original) {
        var body = Possession.body(player);
        return body == null ? original.call(player) : body.posX;
    }

    @WrapOperation(
        method = "sendToAllNearExcept",
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/entity/player/EntityPlayerMP;posY:D",
            opcode = Opcodes.GETFIELD))
    private double uraltezauber$hearY(EntityPlayerMP player, Operation<Double> original) {
        var body = Possession.body(player);
        return body == null ? original.call(player) : body.posY;
    }

    @WrapOperation(
        method = "sendToAllNearExcept",
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/entity/player/EntityPlayerMP;posZ:D",
            opcode = Opcodes.GETFIELD))
    private double uraltezauber$hearZ(EntityPlayerMP player, Operation<Double> original) {
        var body = Possession.body(player);
        return body == null ? original.call(player) : body.posZ;
    }
}
