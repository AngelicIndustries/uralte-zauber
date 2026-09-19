package org.fentanylsolutions.uraltezauber.mixins.early;

import java.util.Set;

import net.minecraft.entity.EntityTracker;
import net.minecraft.entity.EntityTrackerEntry;
import net.minecraft.world.WorldServer;

import org.fentanylsolutions.uraltezauber.common.spell.Possession;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityTracker.class)
public abstract class MixinPossessionTracker {

    @Shadow
    private Set trackedEntities;
    @Shadow
    private WorldServer theWorld;

    @Inject(method = "updateTrackedEntities", at = @At("RETURN"))
    private void uraltezauber$movingRemoteView(CallbackInfo ci) {
        if (theWorld.getTotalWorldTime() % 4 != 0) return;
        for (Object object : theWorld.playerEntities) {
            var player = (net.minecraft.entity.player.EntityPlayerMP) object;
            if (Possession.active(player))
                for (Object entry : trackedEntities) ((EntityTrackerEntry) entry).tryStartWachingThis(player);
        }
    }
}
