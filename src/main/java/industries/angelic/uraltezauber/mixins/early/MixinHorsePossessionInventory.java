package industries.angelic.uraltezauber.mixins.early;

import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.inventory.AnimalChest;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import industries.angelic.uraltezauber.mixininterfaces.IPossessionHorse;

@Mixin(EntityHorse.class)
public abstract class MixinHorsePossessionInventory implements IPossessionHorse {

    @Accessor("horseChest")
    public abstract AnimalChest uraltezauber$inventory();
}
