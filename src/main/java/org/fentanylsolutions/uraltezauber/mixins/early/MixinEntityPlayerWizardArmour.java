package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.common.item.WizardArmourEventHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

/** Wizard clothing does not reveal an invisible player like ordinary armour does. */
@Mixin(EntityPlayer.class)
public abstract class MixinEntityPlayerWizardArmour {

    @ModifyReturnValue(method = "getArmorVisibility", at = @At("RETURN"))
    private float uraltezauber$ignoreWizardClothing(float original) {
        ItemStack[] armour = ((EntityPlayer) (Object) this).inventory.armorInventory;
        return WizardArmourEventHandler.withoutWizardArmourVisibility(original, armour);
    }
}
