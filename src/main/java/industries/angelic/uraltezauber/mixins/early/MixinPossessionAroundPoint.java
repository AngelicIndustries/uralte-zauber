package industries.angelic.uraltezauber.mixins.early;

import net.minecraft.entity.player.EntityPlayerMP;

import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import industries.angelic.uraltezauber.common.spell.Possession;

/**
 * As {@link MixinPossessionNearbyPackets}, for the packets mods send to everyone around a point through Forge's
 * network wrapper: a creature's attack animation, a spell's burst. Forge's own selector is an anonymous class, so this
 * is optional: should it ever move, the packets go by the player's own body as before.
 */
@Pseudo
@Mixin(targets = "cpw.mods.fml.common.network.FMLOutboundHandler$OutboundTarget$7")
public abstract class MixinPossessionAroundPoint {

    @WrapOperation(
        method = "selectNetworks",
        remap = false,
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/entity/player/EntityPlayerMP;posX:D",
            opcode = Opcodes.GETFIELD,
            remap = true),
        require = 0)
    private double uraltezauber$seeX(EntityPlayerMP player, Operation<Double> original) {
        var body = Possession.body(player);
        return body == null ? original.call(player) : body.posX;
    }

    @WrapOperation(
        method = "selectNetworks",
        remap = false,
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/entity/player/EntityPlayerMP;posY:D",
            opcode = Opcodes.GETFIELD,
            remap = true),
        require = 0)
    private double uraltezauber$seeY(EntityPlayerMP player, Operation<Double> original) {
        var body = Possession.body(player);
        return body == null ? original.call(player) : body.posY;
    }

    @WrapOperation(
        method = "selectNetworks",
        remap = false,
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/entity/player/EntityPlayerMP;posZ:D",
            opcode = Opcodes.GETFIELD,
            remap = true),
        require = 0)
    private double uraltezauber$seeZ(EntityPlayerMP player, Operation<Double> original) {
        var body = Possession.body(player);
        return body == null ? original.call(player) : body.posZ;
    }
}
