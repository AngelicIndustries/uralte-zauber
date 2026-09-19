package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.inventory.AnimalChest;

import org.fentanylsolutions.uraltezauber.mixininterfaces.IPossessionHorse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(EntityHorse.class)
public abstract class MixinHorsePossessionInventory implements IPossessionHorse {

    @Accessor("horseChest")
    public abstract AnimalChest uraltezauber$inventory();
}
