package industries.angelic.uraltezauber.mixins.early;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import industries.angelic.uraltezauber.compat.roguelike.WizardTrial;

@Mixin(World.class)
public abstract class MixinWorldWizardSeals {

    @Inject(method = "getCollidingBoundingBoxes", at = @At("RETURN"))
    private void uraltezauber$sealRoom(Entity entity, AxisAlignedBB bounds,
        CallbackInfoReturnable<List<AxisAlignedBB>> callback) {
        WizardTrial.collide((World) (Object) this, bounds, callback.getReturnValue());
    }
}
