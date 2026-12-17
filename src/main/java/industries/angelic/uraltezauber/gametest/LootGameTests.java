package industries.angelic.uraltezauber.gametest;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.WeightedRandomChestContent;
import net.minecraftforge.common.ChestGenHooks;

import industries.angelic.uraltezauber.api.spell.SpellAvailability;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.SpellTier;
import industries.angelic.uraltezauber.api.wand.WandData;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;
import industries.angelic.uraltezauber.common.wand.WandMaterial;
import industries.angelic.uraltezauber.common.world.SpellBookLoot;
import industries.angelic.uraltezauber.common.world.WandLoot;
import industries.angelic.uraltezauber.config.WorldgenConfig;

public final class LootGameTests {

    private LootGameTests() {}

    @GameTest(description = "Exploration chests roll valid spellbooks once per selection and leave villages alone")
    public static void spellbooks(TestContext t) {
        SpellBookLoot.register(); // A second registration must not double the chance.
        checkTable(
            t,
            ChestGenHooks.DUNGEON_CHEST,
            WorldgenConfig.dungeonBookWeight,
            SpellTier.NOVICE,
            SpellTier.APPRENTICE);
        checkTable(
            t,
            ChestGenHooks.MINESHAFT_CORRIDOR,
            WorldgenConfig.mineshaftBookWeight,
            SpellTier.NOVICE,
            SpellTier.NOVICE);
        checkTable(
            t,
            ChestGenHooks.PYRAMID_DESERT_CHEST,
            WorldgenConfig.templeBookWeight,
            SpellTier.NOVICE,
            SpellTier.ADVANCED);
        checkTable(
            t,
            ChestGenHooks.PYRAMID_JUNGLE_CHEST,
            WorldgenConfig.templeBookWeight,
            SpellTier.NOVICE,
            SpellTier.ADVANCED);
        checkTable(
            t,
            ChestGenHooks.STRONGHOLD_CORRIDOR,
            WorldgenConfig.strongholdBookWeight,
            SpellTier.NOVICE,
            SpellTier.MASTER);
        checkTable(
            t,
            ChestGenHooks.STRONGHOLD_CROSSING,
            WorldgenConfig.strongholdBookWeight,
            SpellTier.NOVICE,
            SpellTier.MASTER);
        checkTable(
            t,
            ChestGenHooks.STRONGHOLD_LIBRARY,
            WorldgenConfig.libraryBookWeight,
            SpellTier.APPRENTICE,
            SpellTier.MASTER);
        for (String excluded : new String[] { ChestGenHooks.VILLAGE_BLACKSMITH, ChestGenHooks.BONUS_CHEST,
            ChestGenHooks.PYRAMID_JUNGLE_DISPENSER }) {
            for (WeightedRandomChestContent entry : ChestGenHooks.getItems(excluded, new Random(17))) {
                t.check(
                    entry.theItemId.getItem() != ModItems.SPELL_BOOK
                        && entry.theItemId.getItem() != ModItems.RUINED_SPELL_BOOK,
                    "unexpected book in " + excluded);
            }
        }
        t.sequence()
            .succeed();
    }

    @GameTest(description = "Wand components and higher crystals are found in ruins")
    public static void wandParts(TestContext t) {
        WandLoot.register();
        checkParts(
            t,
            ChestGenHooks.DUNGEON_CHEST,
            WandMaterial.COPPER,
            WandMaterial.IRON,
            WandMaterial.GOLD,
            WandMaterial.OAK,
            WandMaterial.SPRUCE);
        checkParts(
            t,
            ChestGenHooks.PYRAMID_DESERT_CHEST,
            WandMaterial.GRAND,
            WandMaterial.EMERALD,
            WandMaterial.AMETHYST);
        checkParts(
            t,
            ChestGenHooks.PYRAMID_JUNGLE_CHEST,
            WandMaterial.GRAND,
            WandMaterial.EMERALD,
            WandMaterial.AMETHYST);
        checkParts(t, ChestGenHooks.STRONGHOLD_CROSSING, WandMaterial.GRAND, WandMaterial.DIAMOND);
        checkParts(t, ChestGenHooks.STRONGHOLD_CORRIDOR, WandMaterial.GRAND, WandMaterial.DIAMOND);
        checkParts(t, ChestGenHooks.STRONGHOLD_LIBRARY, WandMaterial.PRISMATIC);
        checkParts(t, ChestGenHooks.VILLAGE_BLACKSMITH);
        t.sequence()
            .succeed();
    }

    private static void checkParts(TestContext t, String category, WandMaterial... expected) {
        Set<WandMaterial> missing = new HashSet<>(java.util.Arrays.asList(expected));
        for (WeightedRandomChestContent entry : ChestGenHooks.getItems(category, new Random(17))) {
            WandMaterial part = WandMaterial.of(entry.theItemId);
            if (part == null || part == WandMaterial.BLAZE
                || part == WandMaterial.CRYSTAL
                || part == WandMaterial.SHARD) continue;
            t.check(missing.remove(part) && entry.itemWeight > 0, "unexpected or repeated " + part + " in " + category);
        }
        t.check(missing.isEmpty(), "missing " + missing + " in " + category);
    }

    private static void checkTable(TestContext t, String category, int weight, SpellTier min, SpellTier max) {
        Random random = new Random(41);
        int choices = 0;
        for (SpellDefinition spell : SpellDataManager.current()
            .values()) {
            if (eligible(spell, min, max)) choices++;
        }
        int books = 0, ruined = 0;
        for (WeightedRandomChestContent entry : ChestGenHooks.getItems(category, random)) {
            if (entry.theItemId.getItem() == ModItems.RUINED_SPELL_BOOK) {
                ruined++;
                t.check(entry.itemWeight == WorldgenConfig.mineshaftRuinedBookWeight, "ruined book weight");
            }
            if (entry.theItemId.getItem() != ModItems.SPELL_BOOK) continue;
            books++;
            t.check(entry.itemWeight == weight, "wrong weight in " + category);
            // Forge's single-item lookup copies the template. Full chest generation can reuse it many times.
            checkBook(t, category, entry.theItemId, min, max);
            InventoryBasic chest = new InventoryBasic("loot", false, 1);
            Set<ResourceLocation> rolls = new HashSet<>();
            for (int i = 0; i < 64; i++) {
                chest.setInventorySlotContents(0, null);
                WeightedRandomChestContent
                    .generateChestContents(random, new WeightedRandomChestContent[] { entry }, chest, 1);
                rolls.add(checkBook(t, category, chest.getStackInSlot(0), min, max));
            }
            t.check(choices == 1 || rolls.size() > 1, "one spell repeated for every roll in " + category);
        }
        t.check(books == (weight > 0 && choices > 0 ? 1 : 0), "intact book entry count in " + category);
        boolean mine = category.equals(ChestGenHooks.MINESHAFT_CORRIDOR);
        t.check(
            ruined == (mine && WorldgenConfig.mineshaftRuinedBookWeight > 0 ? 1 : 0),
            "ruined book entry count in " + category);
    }

    private static ResourceLocation checkBook(TestContext t, String category, ItemStack stack, SpellTier min,
        SpellTier max) {
        t.check(
            stack != null && stack.getItem() == ModItems.SPELL_BOOK && stack.stackSize == 1,
            "single book in " + category);
        ResourceLocation id = ModItems.SPELL_BOOK.getSpellId(stack);
        SpellDefinition spell = SpellDataManager.current()
            .get(id);
        t.check(spell != null && eligible(spell, min, max), "ineligible spell " + id + " in " + category);
        return id;
    }

    private static boolean eligible(SpellDefinition spell, SpellTier min, SpellTier max) {
        SpellTier tier = spell.getTier();
        return !WandData.DEFAULT_SPELL.equals(spell.getId()) && !WandData.EMPTY_SPELL.equals(spell.getId())
            && spell.isAvailableFrom(SpellAvailability.BOOK)
            && spell.isAvailableFrom(SpellAvailability.TREASURE)
            && tier.compareTo(min) >= 0
            && tier.compareTo(max) <= 0;
    }
}
