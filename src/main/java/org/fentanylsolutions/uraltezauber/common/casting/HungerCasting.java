package org.fentanylsolutions.uraltezauber.common.casting;

import net.minecraft.entity.player.EntityPlayer;

import org.fentanylsolutions.uraltezauber.api.artefact.ArtefactAccess;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.mixins.early.MixinFoodStatsAccessor;

/**
 * Demonic Seal: a wand spell its wand can't pay for is paid with hunger instead, one food point for every 5 mana,
 * rounded
 * up. Continuous spells, which pay as they go, can't be paid this way.
 */
public final class HungerCasting {

    static final int MANA_PER_FOOD_POINT = 5;

    public static int foodCost(int manaCost) {
        return Math.max(1, (manaCost + MANA_PER_FOOD_POINT - 1) / MANA_PER_FOOD_POINT);
    }

    /** Whether the player may pay a spell of this cost with hunger, and has the food for it. */
    static boolean canPay(EntityPlayer player, int manaCost, boolean continuous) {
        return !continuous && !player.capabilities.isCreativeMode
            && ArtefactAccess.isActive(player, ModItems.CHARM_HUNGER_CASTING)
            && player.getFoodStats()
                .getFoodLevel() >= foodCost(manaCost);
    }

    /** Takes the hunger for a spell of this cost. */
    static void pay(EntityPlayer player, int manaCost) {
        int food = player.getFoodStats()
            .getFoodLevel();
        ((MixinFoodStatsAccessor) player.getFoodStats())
            .uraltezauber$setFoodLevel(Math.max(0, food - foodCost(manaCost)));
    }

    private HungerCasting() {}
}
