package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.entity.player.EntityPlayer;

import org.fentanylsolutions.uraltezauber.client.particle.PossessionEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

@Mixin(Minecraft.class)
public abstract class MixinPossessionSound {

    @WrapOperation(
        method = "runGameLoop",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/audio/SoundHandler;setListener(Lnet/minecraft/entity/player/EntityPlayer;F)V"))
    private void uraltezauber$remoteEars(SoundHandler handler, EntityPlayer player, float partial,
        Operation<Void> original) {
        original.call(handler, PossessionEffects.cameraPlayer(player), partial);
    }
}
