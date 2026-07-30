package org.fentanylsolutions.uraltezauber.common.item;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;

import cpw.mods.fml.common.registry.GameRegistry;

public final class ModItems {

    public static final Item NOVICE_WAND = new ItemNoviceWand();
    public static final Item APPRENTICE_WAND = new ItemApprenticeWand();
    public static final Item ADVANCED_WAND = new ItemAdvancedWand();
    public static final Item MASTER_WAND = new ItemMasterWand();
    public static final ItemArcaneTome ARCANE_TOME = new ItemArcaneTome();
    public static final ItemSpellBook SPELL_BOOK = new ItemSpellBook();
    public static final ItemSpellScroll SPELL_SCROLL = new ItemSpellScroll();
    public static final Item BLANK_SCROLL = new ItemBlankScroll();
    public static final Item IDENTIFICATION_SCROLL = new ItemIdentificationScroll();
    public static final Item MAGIC_CRYSTAL = new ItemMagicCrystal();

    private static boolean registered;

    public static void register() {
        if (registered) {
            throw new IllegalStateException("Uralte Zauber items are already registered");
        }
        registered = true;
        GameRegistry.registerItem(NOVICE_WAND, "novice_wand");
        GameRegistry.registerItem(APPRENTICE_WAND, "apprentice_wand");
        GameRegistry.registerItem(ADVANCED_WAND, "advanced_wand");
        GameRegistry.registerItem(MASTER_WAND, "master_wand");
        GameRegistry.registerItem(ARCANE_TOME, "arcane_tome");
        GameRegistry.registerItem(SPELL_BOOK, "spell_book");
        GameRegistry.registerItem(SPELL_SCROLL, "spell_scroll");
        GameRegistry.registerItem(BLANK_SCROLL, "blank_scroll");
        GameRegistry.registerItem(IDENTIFICATION_SCROLL, "identification_scroll");
        GameRegistry.registerItem(MAGIC_CRYSTAL, "magic_crystal");
        GameRegistry.addShapelessRecipe(new ItemStack(BLANK_SCROLL), Items.paper, Items.string);
    }

    public static Item getWand(SpellTier tier) {
        return switch (tier) {
            case NOVICE -> NOVICE_WAND;
            case APPRENTICE -> APPRENTICE_WAND;
            case ADVANCED -> ADVANCED_WAND;
            case MASTER -> MASTER_WAND;
        };
    }

    private ModItems() {}
}
