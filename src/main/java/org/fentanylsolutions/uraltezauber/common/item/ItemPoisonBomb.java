package org.fentanylsolutions.uraltezauber.common.item;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandCompat;
import org.fentanylsolutions.uraltezauber.common.entity.EntityPoisonBomb;
import org.fentanylsolutions.uraltezauber.common.spell.PoisonBombStats;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

/** Standalone official Poison Bomb consumable. */
public final class ItemPoisonBomb extends Item {

    public static final int COOLDOWN_TICKS = 20;

    private static final String THROW_SOUND = UralteZauber.MODID + ":entity.poison_bomb.throw";

    private final Map<EntityPlayer, Integer> nextUseTick = new WeakHashMap<>();

    ItemPoisonBomb() {
        setMaxStackSize(16);
        setCreativeTab(CreativeTabs.tabMisc);
        setUnlocalizedName("uraltezauber.poison_bomb");
        setTextureName("uraltezauber:poison_bomb");
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) {
            return PlayerHandCompat.markClientInteraction(stack, true);
        }
        if (isCoolingDown(player)) {
            return stack;
        }
        PoisonBombStats stats = PoisonBombStats.base(
            SpellDataManager.current()
                .require(SpellIds.POISON_BOMB));
        if (!stats.isSupported()) {
            return stack;
        }

        EntityPoisonBomb bomb = new EntityPoisonBomb(world, player, stats);
        if (!world.spawnEntityInWorld(bomb)) {
            return stack;
        }
        if (!player.capabilities.isCreativeMode) {
            stack.stackSize--;
        }
        nextUseTick.put(player, saturatingAdd(player.ticksExisted, COOLDOWN_TICKS));
        player.swingItem();
        world.playSoundAtEntity(player, THROW_SOUND, 0.5F, 0.4F / (itemRand.nextFloat() * 0.4F + 0.8F));
        return stack;
    }

    boolean isCoolingDown(EntityPlayer player) {
        Integer readyTick = nextUseTick.get(player);
        if (readyTick == null || player.ticksExisted >= readyTick) {
            nextUseTick.remove(player);
            return false;
        }
        return true;
    }

    private static int saturatingAdd(int value, int increment) {
        return value > Integer.MAX_VALUE - increment ? Integer.MAX_VALUE : value + increment;
    }
}
