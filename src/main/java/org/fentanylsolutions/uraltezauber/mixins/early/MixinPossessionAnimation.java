package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.entity.EntityLivingBase;

import org.fentanylsolutions.uraltezauber.common.spell.Possession;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

/** The controller already swung locally. A delayed server echo must not restart that animation. */
@Mixin(NetHandlerPlayClient.class)
public abstract class MixinPossessionAnimation {

    @WrapOperation(
        method = "handleAnimation",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityLivingBase;swingItem()V"))
    private void uraltezauber$predictedSwing(EntityLivingBase entity, Operation<Void> original) {
        if (entity != Possession.body(Minecraft.getMinecraft().thePlayer)) original.call(entity);
    }
}
