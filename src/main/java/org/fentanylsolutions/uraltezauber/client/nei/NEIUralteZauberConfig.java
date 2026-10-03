package org.fentanylsolutions.uraltezauber.client.nei;

import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.Tags;
import org.fentanylsolutions.uraltezauber.common.block.ModBlocks;

import codechicken.nei.api.API;
import codechicken.nei.api.IConfigureNEI;

/** Discovered by NEI only; never referenced from common/server initialization. */
public final class NEIUralteZauberConfig implements IConfigureNEI {

    @Override
    public void loadConfig() {
        ImbuementRecipeHandler handler = new ImbuementRecipeHandler();
        API.registerRecipeHandler(handler);
        API.registerUsageHandler(handler);
        API.addRecipeCatalyst(new ItemStack(ModBlocks.IMBUEMENT_ALTAR), handler);
        ArmourUpgradeRecipeHandler upgrades = new ArmourUpgradeRecipeHandler();
        API.registerRecipeHandler(upgrades);
        API.registerUsageHandler(upgrades);
        API.addRecipeCatalyst(new ItemStack(ModBlocks.ARCANE_WORKBENCH), upgrades);
    }

    @Override
    public String getName() {
        return "Uralte Zauber";
    }

    @Override
    public String getVersion() {
        return Tags.VERSION;
    }
}
