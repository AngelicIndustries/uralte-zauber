package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.util.FoodStats;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Sets the food level exactly, for a Demonic Seal's hunger casting; vanilla only adds to it. */
@Mixin(FoodStats.class)
public interface MixinFoodStatsAccessor {

    @Accessor("foodLevel")
    void uraltezauber$setFoodLevel(int foodLevel);
}
