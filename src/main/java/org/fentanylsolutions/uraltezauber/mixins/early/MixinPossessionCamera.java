package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.client.entity.EntityClientPlayerMP;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.entity.player.EntityPlayer;

import org.fentanylsolutions.uraltezauber.client.particle.PossessionEffects;
import org.fentanylsolutions.uraltezauber.common.spell.Possession;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

@Mixin(EntityRenderer.class)
public abstract class MixinPossessionCamera {

    @Shadow
    private float fovModifierHand;
    @Shadow
    private float fovModifierHandPrev;
    @Shadow
    private float fovMultiplierTemp;

    @Inject(method = "updateFovModifierHand", at = @At("HEAD"), cancellable = true)
    private void uraltezauber$noCasterMovementFov(CallbackInfo ci) {
        if (Possession.active(net.minecraft.client.Minecraft.getMinecraft().thePlayer)) {
            // Neutralize only the player movement/use multiplier, preserving configured FOV and world effects.
            fovModifierHand = fovModifierHandPrev = fovMultiplierTemp = 1;
            ci.cancel();
        }
    }

    @WrapOperation(
        method = "getMouseOver",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/WorldClient;getEntitiesWithinAABBExcludingEntity(Lnet/minecraft/entity/Entity;Lnet/minecraft/util/AxisAlignedBB;)Ljava/util/List;"))
    private java.util.List uraltezauber$doNotTargetOwnBody(net.minecraft.client.multiplayer.WorldClient world,
        net.minecraft.entity.Entity camera, net.minecraft.util.AxisAlignedBB bounds,
        Operation<java.util.List> original) {
        var result = original.call(world, camera, bounds);
        var body = Possession.body(net.minecraft.client.Minecraft.getMinecraft().thePlayer);
        if (body != null) result.remove(body);
        return result;
    }

    @WrapOperation(
        method = "updateCameraAndRender",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/EntityClientPlayerMP;setAngles(FF)V"))
    private void uraltezauber$lookThroughMob(EntityClientPlayerMP player, float yaw, float pitch,
        Operation<Void> original) {
        if (Possession.active(player)) PossessionEffects.look(yaw, pitch);
        else original.call(player, yaw, pitch);
    }

    @WrapOperation(
        method = "renderWorld",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ActiveRenderInfo;updateRenderInfo(Lnet/minecraft/entity/player/EntityPlayer;Z)V"))
    private void uraltezauber$remoteBillboards(EntityPlayer player, boolean reverse, Operation<Void> original) {
        original.call(PossessionEffects.cameraPlayer(player), reverse);
    }
}
