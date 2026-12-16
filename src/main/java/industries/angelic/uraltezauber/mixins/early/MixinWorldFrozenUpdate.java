package industries.angelic.uraltezauber.mixins.early;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import industries.angelic.uraltezauber.common.statue.FrozenEntityEventHandler;
import industries.angelic.uraltezauber.common.statue.MultipartEntitySupport;

/**
 * Skips a statue's whole update, not only the part {@code LivingUpdateEvent} can cancel: a mob's own {@code onUpdate}
 * override goes on after {@code super.onUpdate()}. The world still moves the statue between chunks afterwards.
 * Players keep their update, which also sends them their chunks; the event holds them still. A statue that has never
 * updated still gets its first update, with the living update cancelled.
 */
@Mixin(World.class)
public abstract class MixinWorldFrozenUpdate {

    @WrapOperation(
        method = "updateEntityWithOptionalForce",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;onUpdate()V"))
    private void uraltezauber$holdStatues(Entity entity, Operation<Void> original) {
        if (entity instanceof EntityLivingBase living && !(entity instanceof EntityPlayer)
            && FrozenEntityEventHandler.holdStill(living)) {
            // A statue that has never updated, as one a client first sees frozen or one loaded again with its
            // chunk, updates once, so what shapes it is placed at all: a long fish's tail otherwise reached for the
            // world's origin, and on the server its parts kept the shape they were built with
            MixinEntityFirstUpdateAccessor first = (MixinEntityFirstUpdateAccessor) entity;
            if (!first.uraltezauber$isFirstUpdate()) return;
            original.call(entity);
            // Cancelling the living update ends it before vanilla marks the first one done
            first.uraltezauber$setFirstUpdate(false);
            if (entity.worldObj.isRemote) {
                // What it draws by now lies about where it stands
                industries.angelic.uraltezauber.client.render.StatuePoseCache.updatedHere(living);
            } else {
                MultipartEntitySupport.recaptureParts(living);
            }
            return;
        }
        original.call(entity);
    }
}
