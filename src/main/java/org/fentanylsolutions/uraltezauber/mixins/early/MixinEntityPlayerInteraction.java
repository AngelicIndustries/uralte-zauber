package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;

import org.fentanylsolutions.uraltezauber.api.minion.ISummonedCreature;
import org.fentanylsolutions.uraltezauber.common.minion.SummonedCreatureInteraction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Makes a successful minion dismissal consume the entity interaction. */
@Mixin(EntityPlayer.class)
public abstract class MixinEntityPlayerInteraction {

    @Inject(method = "interactWith", at = @At("HEAD"), cancellable = true)
    private void uraltezauber$dismissOwnedMinion(Entity target, CallbackInfoReturnable<Boolean> callback) {
        if (target instanceof ISummonedCreature creature
            && SummonedCreatureInteraction.tryDismiss(creature, (EntityPlayer) (Object) this)) {
            // EntityInteractEvent cancellation returns false in 1.7.10. The client interprets that as a failed
            // interaction and immediately uses the held wand in air, summoning a replacement. Returning true from
            // EntityPlayer itself consumes the interaction on both sides without casting the held spell.
            callback.setReturnValue(true);
        }
    }
}
