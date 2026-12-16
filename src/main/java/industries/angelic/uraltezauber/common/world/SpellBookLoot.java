package industries.angelic.uraltezauber.common.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.WeightedRandomChestContent;
import net.minecraftforge.common.ChestGenHooks;

import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.SpellTier;
import industries.angelic.uraltezauber.api.wand.WandData;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.spell.SpellBookPool;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;
import industries.angelic.uraltezauber.config.WorldgenConfig;

/** One weighted entry per chest category, independent of the number of registered spells. */
public final class SpellBookLoot extends WeightedRandomChestContent {

    private static boolean registered;
    private final SpellTier lowest, highest;

    private SpellBookLoot(int weight, SpellTier lowest, SpellTier highest) {
        super(new ItemStack(ModItems.SPELL_BOOK), 1, 1, weight);
        this.lowest = lowest;
        this.highest = highest;
    }

    public static void register() {
        if (registered) return;
        registered = true;
        add(ChestGenHooks.DUNGEON_CHEST, WorldgenConfig.dungeonBookWeight, SpellTier.NOVICE, SpellTier.APPRENTICE);
        add(ChestGenHooks.MINESHAFT_CORRIDOR, WorldgenConfig.mineshaftBookWeight, SpellTier.NOVICE, SpellTier.NOVICE);
        if (WorldgenConfig.mineshaftRuinedBookWeight > 0) {
            ChestGenHooks.addItem(
                ChestGenHooks.MINESHAFT_CORRIDOR,
                new WeightedRandomChestContent(
                    new ItemStack(ModItems.RUINED_SPELL_BOOK),
                    1,
                    1,
                    WorldgenConfig.mineshaftRuinedBookWeight));
        }
        add(ChestGenHooks.PYRAMID_DESERT_CHEST, WorldgenConfig.templeBookWeight, SpellTier.NOVICE, SpellTier.ADVANCED);
        add(ChestGenHooks.PYRAMID_JUNGLE_CHEST, WorldgenConfig.templeBookWeight, SpellTier.NOVICE, SpellTier.ADVANCED);
        add(ChestGenHooks.STRONGHOLD_CORRIDOR, WorldgenConfig.strongholdBookWeight, SpellTier.NOVICE, SpellTier.MASTER);
        add(ChestGenHooks.STRONGHOLD_CROSSING, WorldgenConfig.strongholdBookWeight, SpellTier.NOVICE, SpellTier.MASTER);
        add(ChestGenHooks.STRONGHOLD_LIBRARY, WorldgenConfig.libraryBookWeight, SpellTier.APPRENTICE, SpellTier.MASTER);
    }

    private static void add(String category, int weight, SpellTier lowest, SpellTier highest) {
        if (weight > 0) ChestGenHooks.addItem(category, new SpellBookLoot(weight, lowest, highest));
    }

    static ItemStack draw(Random random, SpellTier lowest, SpellTier highest) {
        List<SpellDefinition> candidates = new ArrayList<>();
        for (SpellDefinition spell : SpellDataManager.current()
            .values()) {
            SpellTier tier = spell.getTier();
            if (tier.compareTo(lowest) < 0 || tier.compareTo(highest) > 0) continue;
            if (SpellBookPool.isTreasure(spell) && !WandData.DEFAULT_SPELL.equals(spell.getId())) candidates.add(spell);
        }
        return SpellBookPool.draw(candidates, random, null);
    }

    /** Forge's getOneItem copies the template directly. Resolve it before selection, as enchanted books do. */
    public WeightedRandomChestContent resolve(Random random) {
        ItemStack first = draw(random, lowest, highest);
        if (first == null) return null;
        return new WeightedRandomChestContent(first, 1, 1, itemWeight) {

            private boolean used;

            @Override
            protected ItemStack[] generateChestContent(Random rng, IInventory inventory) {
                // A chest may select this same entry more than once. Each subsequent book gets its own roll.
                if (!used) {
                    used = true;
                    return new ItemStack[] { first.copy() };
                }
                ItemStack next = draw(rng, lowest, highest);
                return next == null ? new ItemStack[0] : new ItemStack[] { next };
            }
        };
    }
}
