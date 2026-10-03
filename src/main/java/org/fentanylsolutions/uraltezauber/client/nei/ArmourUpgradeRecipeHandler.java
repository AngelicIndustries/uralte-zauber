package org.fentanylsolutions.uraltezauber.client.nei;

import java.util.Arrays;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.item.WizardArmourClass;
import org.fentanylsolutions.uraltezauber.common.recipe.ArmourUpgrades;

import codechicken.nei.PositionedStack;
import codechicken.nei.recipe.TemplateRecipeHandler;

/** Workbench class upgrades are transformations, not ordinary crafting-table recipes. */
public final class ArmourUpgradeRecipeHandler extends TemplateRecipeHandler {

    private static final String ID = "uraltezauber.armour_upgrade";

    @Override
    public String getRecipeName() {
        return StatCollector.translateToLocal("nei.uraltezauber.armour_upgrade.title");
    }

    @Override
    public String getGuiTexture() {
        return "minecraft:textures/gui/container/crafting_table.png";
    }

    @Override
    public String getOverlayIdentifier() {
        return ID;
    }

    @Override
    public int getRecipeHeight(int recipe) {
        return 108;
    }

    @Override
    public int recipiesPerPage() {
        return 1;
    }

    @Override
    public void loadCraftingRecipes(String outputId, Object... results) {
        if (ID.equals(outputId)) addRecipes(null, false);
        else super.loadCraftingRecipes(outputId, results);
    }

    @Override
    public void loadCraftingRecipes(ItemStack result) {
        addRecipes(result, false);
    }

    @Override
    public void loadUsageRecipes(ItemStack ingredient) {
        addRecipes(ingredient, true);
    }

    private void addRecipes(ItemStack query, boolean usage) {
        for (WizardArmourClass armourClass : WizardArmourClass.values()) {
            if (armourClass.upgradeItem() == null) continue;
            for (SpellElement element : SpellElement.values()) for (int slot = 0; slot < 4; slot++) {
                ItemStack input = new ItemStack(ModItems.getWizardArmour(slot, element));
                ItemStack upgrade = new ItemStack(armourClass.upgradeItem());
                ItemStack output = ArmourUpgrades.preview(input, upgrade);
                if (output != null && (query == null
                    || (usage ? query.getItem() == input.getItem() || query.getItem() == upgrade.getItem()
                        : query.getItem() == output.getItem())))
                    arecipes.add(new UpgradeRecipe(input, upgrade, output));
            }
        }
    }

    @Override
    public void drawBackground(int recipe) {
        for (int x : new int[] { 24, 60, 120 }) {
            Gui.drawRect(x - 1, 19, x + 17, 37, 0xff40384a);
            Gui.drawRect(x, 20, x + 16, 36, 0xffc6bdd0);
        }
        Gui.drawRect(88, 27, 111, 30, 0xff8b72b3);
        Gui.drawRect(108, 24, 111, 33, 0xff8b72b3);
    }

    @Override
    public void drawExtras(int recipe) {
        Minecraft.getMinecraft().fontRenderer.drawSplitString(
            StatCollector.translateToLocal("nei.uraltezauber.armour_upgrade.instructions"),
            4,
            48,
            160,
            0x404040);
    }

    private final class UpgradeRecipe extends CachedRecipe {

        private final List<PositionedStack> ingredients;
        private final PositionedStack result;

        UpgradeRecipe(ItemStack armour, ItemStack upgrade, ItemStack result) {
            ingredients = Arrays.asList(new PositionedStack(armour, 24, 20), new PositionedStack(upgrade, 60, 20));
            this.result = new PositionedStack(result, 120, 20);
        }

        @Override
        public List<PositionedStack> getIngredients() {
            return ingredients;
        }

        @Override
        public PositionedStack getResult() {
            return result;
        }
    }
}
