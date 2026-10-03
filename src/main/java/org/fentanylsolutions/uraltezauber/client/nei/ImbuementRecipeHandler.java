package org.fentanylsolutions.uraltezauber.client.nei;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.api.spellbook.SpellBookData;
import org.fentanylsolutions.uraltezauber.common.block.ModBlocks;
import org.fentanylsolutions.uraltezauber.common.item.ItemWizardArmour;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.item.WizardArmourClass;
import org.fentanylsolutions.uraltezauber.common.recipe.ImbuementRecipes;

import codechicken.nei.PositionedStack;
import codechicken.nei.recipe.TemplateRecipeHandler;

public final class ImbuementRecipeHandler extends TemplateRecipeHandler {

    private static final String ID = "uraltezauber.imbuement";

    @Override
    public String getRecipeName() {
        return StatCollector.translateToLocal("tile.uraltezauber.imbuement_altar.name");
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
        return 122;
    }

    @Override
    public int recipiesPerPage() {
        return 1;
    }

    @Override
    public void loadCraftingRecipes(String outputId, Object... results) {
        if (ID.equals(outputId)) arecipes.addAll(recipes());
        else super.loadCraftingRecipes(outputId, results);
    }

    @Override
    public void loadCraftingRecipes(ItemStack result) {
        for (AltarRecipe recipe : recipes()) for (ItemStack possible : recipe.result.items) {
            if (matches(possible, result)) {
                // Keep the queried book visible instead of cycling away from it.
                if (recipe.randomBook) recipe.result = new PositionedStack(result.copy(), 130, 26);
                arecipes.add(recipe);
                break;
            }
        }
    }

    @Override
    public void loadUsageRecipes(ItemStack input) {
        for (AltarRecipe recipe : recipes()) {
            boolean found = false;
            for (PositionedStack slot : recipe.ingredients)
                for (ItemStack possible : slot.items) if (matches(possible, input)) found = true;
            if (found) arecipes.add(recipe);
        }
    }

    private static boolean matches(ItemStack a, ItemStack b) {
        if (a == null || b == null || a.getItem() != b.getItem()) return false;
        if (a.getItem() == ModItems.SPELL_BOOK)
            return java.util.Objects.equals(SpellBookData.getSpellId(a), SpellBookData.getSpellId(b));
        return a.getItem() instanceof ItemWizardArmour || a.getItemDamage() == b.getItemDamage();
    }

    private List<AltarRecipe> recipes() {
        List<AltarRecipe> rows = new ArrayList<>();
        for (SpellElement element : SpellElement.values()) {
            if (element == SpellElement.MAGIC) continue;
            SpellElement[] dusts = { element, element, element, element };
            int armourSlots = WizardArmourClass.values().length * 4;
            for (int slot = 0; slot < armourSlots + 2; slot++) {
                ItemStack input = slot < armourSlots
                    ? new ItemStack(ModItems.getWizardArmour(WizardArmourClass.values()[slot / 4], slot % 4, null))
                    : slot == armourSlots ? ModItems.MAGIC_CRYSTAL.createStack(SpellElement.MAGIC)
                        : new ItemStack(ModBlocks.CRYSTAL_BLOCK);
                rows.add(
                    new AltarRecipe(
                        input,
                        element,
                        Collections.singletonList(ImbuementRecipes.preview(input, dusts)),
                        false));
            }
            List<ItemStack> books = new ArrayList<>();
            List<SpellDefinition> choices = ImbuementRecipes.bookCandidates(element, true);
            for (SpellDefinition spell : ImbuementRecipes.bookCandidates(element, false))
                if (!choices.contains(spell)) choices.add(spell);
            for (SpellDefinition spell : choices) books.add(ModItems.SPELL_BOOK.createStack(spell.getId()));
            if (!books.isEmpty())
                rows.add(new AltarRecipe(new ItemStack(ModItems.RUINED_SPELL_BOOK), element, books, true));
        }
        return rows;
    }

    @Override
    public void drawBackground(int recipe) {
        for (PositionedStack slot : arecipes.get(recipe)
            .getIngredients()) drawSlot(slot.relx, slot.rely);
        drawSlot(130, 26);
        Gui.drawRect(90, 32, 118, 36, 0xff8b72b3);
        Gui.drawRect(114, 29, 118, 39, 0xff8b72b3);
    }

    private static void drawSlot(int x, int y) {
        Gui.drawRect(x - 1, y - 1, x + 17, y + 17, 0xff40384a);
        Gui.drawRect(x, y, x + 16, y + 16, 0xffc6bdd0);
    }

    @Override
    public void drawExtras(int recipe) {
        var font = Minecraft.getMinecraft().fontRenderer;
        font.drawString(StatCollector.translateToLocal("nei.uraltezauber.altar.duration"), 4, 73, 0x404040);
        font.drawString(StatCollector.translateToLocal("nei.uraltezauber.altar.start"), 4, 84, 0x404040);
        String key = ((AltarRecipe) arecipes.get(recipe)).randomBook ? "nei.uraltezauber.altar.random"
            : "nei.uraltezauber.altar.matching";
        font.drawSplitString(StatCollector.translateToLocal(key), 4, 96, 160, 0x605070);
    }

    private final class AltarRecipe extends CachedRecipe {

        private final List<PositionedStack> ingredients = new ArrayList<>();
        private PositionedStack result;
        private final boolean randomBook;

        AltarRecipe(ItemStack input, SpellElement element, List<ItemStack> results, boolean randomBook) {
            this.randomBook = randomBook;
            ingredients.add(new PositionedStack(input, 44, 26));
            int[][] positions = { { 44, 4 }, { 22, 26 }, { 66, 26 }, { 44, 48 } };
            for (int[] point : positions)
                ingredients.add(new PositionedStack(ModItems.SPECTRAL_DUST.createStack(element), point[0], point[1]));
            result = new PositionedStack(results, 130, 26);
        }

        @Override
        public List<PositionedStack> getIngredients() {
            return ingredients;
        }

        @Override
        public PositionedStack getResult() {
            result.setPermutationToRender(Math.floorMod(cycleticks / 30, result.items.length));
            return result;
        }
    }
}
