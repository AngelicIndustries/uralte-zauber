package org.fentanylsolutions.uraltezauber.common.recipe;

import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.oredict.ShapedOreRecipe;

import org.fentanylsolutions.uraltezauber.common.item.ItemWizardArmour;

/** Recipes remain registered across server config syncs; availability is checked when crafting. */
public final class WizardArmourRecipe extends ShapedOreRecipe {

    private final ItemWizardArmour armour;

    public WizardArmourRecipe(ItemWizardArmour armour, Object... ingredients) {
        super(new ItemStack(armour), ingredients);
        this.armour = armour;
    }

    @Override
    public boolean matches(InventoryCrafting grid, World world) {
        return armour.isEnabled() && super.matches(grid, world);
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting grid) {
        return armour.isEnabled() ? super.getCraftingResult(grid) : null;
    }

    // Keep the descriptive getRecipeOutput non-null for recipe integrations. NEI filters its
    // display independently; it must not be used as an authoritative crafting result.
}
