package org.fentanylsolutions.uraltezauber.common.item;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.api.wand.BuiltInWandUpgrades;
import org.fentanylsolutions.uraltezauber.api.wand.WandUpgradeRegistry;

import cpw.mods.fml.common.registry.GameRegistry;

public final class ModItems {

    static {
        BuiltInWandUpgrades.register();
    }

    public static final Item NOVICE_WAND = new ItemNoviceWand();
    public static final Item APPRENTICE_WAND = new ItemApprenticeWand();
    public static final Item ADVANCED_WAND = new ItemAdvancedWand();
    public static final Item MASTER_WAND = new ItemMasterWand();
    public static final ItemArcaneTome ARCANE_TOME = new ItemArcaneTome();
    public static final ItemWandUpgrade STORAGE_UPGRADE = new ItemWandUpgrade("storage", BuiltInWandUpgrades.STORAGE);
    public static final ItemWandUpgrade SIPHON_UPGRADE = new ItemWandUpgrade("siphon", BuiltInWandUpgrades.SIPHON);
    public static final ItemWandUpgrade CONDENSER_UPGRADE = new ItemWandUpgrade(
        "condenser",
        BuiltInWandUpgrades.CONDENSER);
    public static final ItemWandUpgrade RANGE_UPGRADE = new ItemWandUpgrade("range", BuiltInWandUpgrades.RANGE);
    public static final ItemWandUpgrade DURATION_UPGRADE = new ItemWandUpgrade(
        "duration",
        BuiltInWandUpgrades.DURATION);
    public static final ItemWandUpgrade COOLDOWN_UPGRADE = new ItemWandUpgrade(
        "cooldown",
        BuiltInWandUpgrades.COOLDOWN);
    public static final ItemWandUpgrade BLAST_UPGRADE = new ItemWandUpgrade("blast", BuiltInWandUpgrades.BLAST);
    public static final ItemWandUpgrade ATTUNEMENT_UPGRADE = new ItemWandUpgrade(
        "attunement",
        BuiltInWandUpgrades.ATTUNEMENT);
    public static final ItemWandUpgrade MELEE_UPGRADE = new ItemWandUpgrade("melee", BuiltInWandUpgrades.MELEE);
    public static final ItemSpellBook SPELL_BOOK = new ItemSpellBook();
    public static final ItemSpellScroll SPELL_SCROLL = new ItemSpellScroll();
    public static final Item BLANK_SCROLL = new ItemBlankScroll();
    public static final Item IDENTIFICATION_SCROLL = new ItemIdentificationScroll();
    public static final Item CRYSTAL_SHARD = new ItemCrystalShard();
    public static final Item MAGIC_CRYSTAL = new ItemMagicCrystal();
    public static final Item GRAND_CRYSTAL = new ItemGrandCrystal();

    static {
        WandUpgradeRegistry.bindDisplayStack(BuiltInWandUpgrades.STORAGE, new ItemStack(STORAGE_UPGRADE));
        WandUpgradeRegistry.bindDisplayStack(BuiltInWandUpgrades.SIPHON, new ItemStack(SIPHON_UPGRADE));
        WandUpgradeRegistry.bindDisplayStack(BuiltInWandUpgrades.CONDENSER, new ItemStack(CONDENSER_UPGRADE));
        WandUpgradeRegistry.bindDisplayStack(BuiltInWandUpgrades.RANGE, new ItemStack(RANGE_UPGRADE));
        WandUpgradeRegistry.bindDisplayStack(BuiltInWandUpgrades.DURATION, new ItemStack(DURATION_UPGRADE));
        WandUpgradeRegistry.bindDisplayStack(BuiltInWandUpgrades.COOLDOWN, new ItemStack(COOLDOWN_UPGRADE));
        WandUpgradeRegistry.bindDisplayStack(BuiltInWandUpgrades.BLAST, new ItemStack(BLAST_UPGRADE));
        WandUpgradeRegistry.bindDisplayStack(BuiltInWandUpgrades.ATTUNEMENT, new ItemStack(ATTUNEMENT_UPGRADE));
        WandUpgradeRegistry.bindDisplayStack(BuiltInWandUpgrades.MELEE, new ItemStack(MELEE_UPGRADE));
    }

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
        GameRegistry.registerItem(STORAGE_UPGRADE, "storage_upgrade");
        GameRegistry.registerItem(SIPHON_UPGRADE, "siphon_upgrade");
        GameRegistry.registerItem(CONDENSER_UPGRADE, "condenser_upgrade");
        GameRegistry.registerItem(RANGE_UPGRADE, "range_upgrade");
        GameRegistry.registerItem(DURATION_UPGRADE, "duration_upgrade");
        GameRegistry.registerItem(COOLDOWN_UPGRADE, "cooldown_upgrade");
        GameRegistry.registerItem(BLAST_UPGRADE, "blast_upgrade");
        GameRegistry.registerItem(ATTUNEMENT_UPGRADE, "attunement_upgrade");
        GameRegistry.registerItem(MELEE_UPGRADE, "melee_upgrade");
        GameRegistry.registerItem(SPELL_BOOK, "spell_book");
        GameRegistry.registerItem(SPELL_SCROLL, "spell_scroll");
        GameRegistry.registerItem(BLANK_SCROLL, "blank_scroll");
        GameRegistry.registerItem(IDENTIFICATION_SCROLL, "identification_scroll");
        GameRegistry.registerItem(CRYSTAL_SHARD, "crystal_shard");
        GameRegistry.registerItem(MAGIC_CRYSTAL, "magic_crystal");
        GameRegistry.registerItem(GRAND_CRYSTAL, "grand_crystal");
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
