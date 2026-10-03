package org.fentanylsolutions.uraltezauber.client.nei;

import java.util.Collections;

import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.Tags;
import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.common.block.ModBlocks;
import org.fentanylsolutions.uraltezauber.common.item.ItemWizardArmour;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.item.WizardArmourClass;

import codechicken.nei.ItemList;
import codechicken.nei.api.API;
import codechicken.nei.api.IConfigureNEI;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Discovered by NEI only; never referenced from common/server initialization. */
public final class NEIUralteZauberConfig implements IConfigureNEI {

    private static boolean armourFiltersRegistered;
    private long lastArmourAvailability = -1;
    private int ticksUntilFilterCheck;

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
        if (!armourFiltersRegistered) {
            armourFiltersRegistered = true;
            // Keep every registered set in NEI's backing cache. Filter at display time so a
            // server config sync or re-enabling a set doesn't require restarting Minecraft.
            for (WizardArmourClass armourClass : WizardArmourClass.values())
                for (SpellElement element : SpellElement.values()) for (int slot = 0; slot < 4; slot++) {
                    ItemWizardArmour item = ModItems.getWizardArmour(armourClass, slot, element);
                    API.setItemListEntries(item, Collections.singletonList(new ItemStack(item)));
                }
            API.addItemFilter(() -> NEIUralteZauberConfig::available);
            API.addRecipeFilter(() -> (recipe, index) -> {
                var result = recipe.getResultStack(index);
                if (result == null || result.items == null || result.items.length == 0) return true;
                for (ItemStack stack : result.items) if (available(stack)) return true;
                return false;
            });
            FMLCommonHandler.instance()
                .bus()
                .register(this);
        }
    }

    private static boolean available(ItemStack stack) {
        return stack == null || !(stack.getItem() instanceof ItemWizardArmour armour) || armour.isEnabled();
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || --ticksUntilFilterCheck > 0) return;
        ticksUntilFilterCheck = 20;
        // 32 cheap boolean checks once a second; rebuild the filter only when settings change.
        long mask = 0;
        for (WizardArmourClass armourClass : WizardArmourClass.values())
            for (SpellElement element : SpellElement.values())
                mask = (mask << 1) | (armourClass.isEnabled(element) ? 1 : 0);
        if (mask != lastArmourAvailability) {
            lastArmourAvailability = mask;
            if (ItemList.loadFinished) ItemList.updateFilter();
        }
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
