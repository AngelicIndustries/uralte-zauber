package industries.angelic.uraltezauber.common.world;

import java.util.Random;

import net.minecraft.util.WeightedRandomChestContent;
import net.minecraftforge.common.ChestGenHooks;

import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.common.wand.WandMaterial;

/** Loose parts in a wizard's study and older, rarer finds in ruins. */
public final class WandLoot {

    private static final WandMaterial[] POMMELS = { WandMaterial.COPPER, WandMaterial.IRON, WandMaterial.GOLD };
    private static final WandMaterial[] RODS = { WandMaterial.OAK, WandMaterial.SPRUCE };
    private static boolean registered;

    private WandLoot() {}

    public static WandMaterial pommel(Random random) {
        return POMMELS[random.nextInt(POMMELS.length)];
    }

    public static WandMaterial woodenRod(Random random) {
        return RODS[random.nextInt(RODS.length)];
    }

    public static void register() {
        if (registered) return;
        registered = true;
        add(ChestGenHooks.DUNGEON_CHEST, 1, POMMELS);
        add(ChestGenHooks.DUNGEON_CHEST, 1, RODS);
        for (String temple : new String[] { ChestGenHooks.PYRAMID_DESERT_CHEST, ChestGenHooks.PYRAMID_JUNGLE_CHEST }) {
            add(temple, 1, WandMaterial.AMETHYST, WandMaterial.EMERALD);
            add(temple, 3, WandMaterial.GRAND);
        }
        for (String hall : new String[] { ChestGenHooks.STRONGHOLD_CORRIDOR, ChestGenHooks.STRONGHOLD_CROSSING }) {
            add(hall, 1, WandMaterial.DIAMOND);
            add(hall, 2, WandMaterial.GRAND);
        }
        add(ChestGenHooks.STRONGHOLD_LIBRARY, 2, WandMaterial.PRISMATIC);
    }

    private static void add(String table, int weight, WandMaterial... parts) {
        for (WandMaterial part : parts)
            ChestGenHooks.addItem(table, new WeightedRandomChestContent(part.stack(SpellElement.MAGIC), 1, 1, weight));
    }
}
