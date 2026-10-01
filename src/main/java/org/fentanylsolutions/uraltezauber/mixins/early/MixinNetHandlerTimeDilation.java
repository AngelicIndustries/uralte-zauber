package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.play.client.C03PacketPlayer;

import org.fentanylsolutions.uraltezauber.common.spell.TimeDilation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(NetHandlerPlayServer.class)
public abstract class MixinNetHandlerTimeDilation {

    @Shadow
    public EntityPlayerMP playerEntity;

    @Inject(method = "processPlayer", at = @At("HEAD"), cancellable = true)
    private void uraltezauber$slowPlayerInput(C03PacketPlayer packet, CallbackInfo ci) {
        if (playerEntity != null && !TimeDilation.acceptPlayerPacket(playerEntity)) ci.cancel();
    }
}
