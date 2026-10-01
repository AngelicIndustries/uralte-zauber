package org.fentanylsolutions.uraltezauber.mixininterfaces;

import net.minecraft.util.AxisAlignedBB;

/** Internal bridge used only by constructs with an oriented collision shape. */
public interface IOrientedEntityBounds {

    void uraltezauber$setOrientedBounds(AxisAlignedBB bounds);
}
