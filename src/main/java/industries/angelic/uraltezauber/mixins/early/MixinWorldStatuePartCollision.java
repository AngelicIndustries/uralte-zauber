package industries.angelic.uraltezauber.mixins.early;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import industries.angelic.uraltezauber.common.statue.MultipartEntitySupport;

/**
 * Lets a multipart statue's parts obstruct movement wherever they are. A chunk returns an entity's parts only when its
 * owner's own box touches the search, so on a long statue anything away from its main box sank into the parts.
 */
@Mixin(World.class)
public abstract class MixinWorldStatuePartCollision {

    @Inject(method = "getCollidingBoundingBoxes", at = @At("RETURN"))
    private void uraltezauber$addStatueParts(Entity entity, AxisAlignedBB box,
        CallbackInfoReturnable<List<AxisAlignedBB>> callback) {
        MultipartEntitySupport.addMissedPartBoxes((World) (Object) this, entity, box, callback.getReturnValue());
    }
}
