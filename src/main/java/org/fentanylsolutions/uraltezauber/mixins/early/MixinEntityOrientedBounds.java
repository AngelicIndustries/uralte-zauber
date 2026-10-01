package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;

import org.fentanylsolutions.uraltezauber.mixininterfaces.IOrientedEntityBounds;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;

/** Vanilla leaves this reference final; only our ice barriers opt in to a specialized AABB. */
@Mixin(Entity.class)
public abstract class MixinEntityOrientedBounds implements IOrientedEntityBounds {

    @Shadow
    @Final
    @Mutable
    public AxisAlignedBB boundingBox;

    @Override
    public void uraltezauber$setOrientedBounds(AxisAlignedBB bounds) {
        boundingBox = bounds;
    }
}
