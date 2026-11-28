package industries.angelic.uraltezauber.mixins.early;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import industries.angelic.uraltezauber.common.spell.Possession;

/** Includes air-use and Q/drop packets, which Forge's block interaction events alone do not cover. */
@Mixin(NetHandlerPlayServer.class)
public abstract class MixinNetHandlerPossession {

    @Shadow
    public EntityPlayerMP playerEntity;

    @Inject(
        method = { "processPlayerDigging", "processPlayerBlockPlacement", "processUseEntity", "processPlayer",
            "processCreativeInventoryAction", "processHeldItemChange" },
        at = @At("HEAD"),
        cancellable = true)
    private void uraltezauber$controlBodyNotInventory(CallbackInfo ci) {
        if (Possession.active(playerEntity)) ci.cancel();
    }

    @Inject(method = "processClickWindow", at = @At("HEAD"), cancellable = true)
    private void uraltezauber$onlyMobInventory(CallbackInfo ci) {
        if (Possession.active(playerEntity)
            && !industries.angelic.uraltezauber.common.spell.PossessionInventory.isOpen(playerEntity)) ci.cancel();
    }
}
