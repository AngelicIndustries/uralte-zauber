package industries.angelic.uraltezauber.common.casting;

import net.minecraft.entity.player.EntityPlayer;

import industries.angelic.uraltezauber.api.artefact.ArtefactAccess;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.mixins.early.MixinFoodStatsAccessor;

/** A Demonic Seal can pay the entire cost of a single cast in food when the mana runs short. */
public final class HungerCasting {

    static final int MANA_PER_FOOD_POINT = 5;

    public static int foodCost(double manaCost) {
        return Math.max(1, (int) Math.ceil(manaCost / MANA_PER_FOOD_POINT));
    }

    /** Held spells and sustained magic always need mana. */
    public static int budget(EntityPlayer player, ChannelProfile profile) {
        if (profile.continuous() || profile.sustained()
            || player.capabilities.isCreativeMode
            || !ArtefactAccess.isActive(player, ModItems.CHARM_HUNGER_CASTING)) return 0;
        return MANA_PER_FOOD_POINT * player.getFoodStats()
            .getFoodLevel();
    }

    /** Whether the player may pay a spell of this cost with hunger, and has the food for it. */
    static boolean canPay(EntityPlayer player, int manaCost, boolean continuous) {
        return !continuous && !player.capabilities.isCreativeMode
            && ArtefactAccess.isActive(player, ModItems.CHARM_HUNGER_CASTING)
            && player.getFoodStats()
                .getFoodLevel() >= foodCost(manaCost);
    }

    /** Takes the hunger for a spell of this cost. */
    public static void pay(EntityPlayer player, double manaCost) {
        int food = player.getFoodStats()
            .getFoodLevel();
        ((MixinFoodStatsAccessor) player.getFoodStats())
            .uraltezauber$setFoodLevel(Math.max(0, food - foodCost(manaCost)));
    }

    private HungerCasting() {}
}
