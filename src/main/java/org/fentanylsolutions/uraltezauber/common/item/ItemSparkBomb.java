package org.fentanylsolutions.uraltezauber.common.item;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandCompat;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySparkBomb;
import org.fentanylsolutions.uraltezauber.common.spell.SparkBombStats;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

/** Standalone official Spark Bomb consumable. */
public final class ItemSparkBomb extends Item {

    public static final int COOLDOWN_TICKS = 20;

    private final Map<EntityPlayer, Integer> nextUseTick = new WeakHashMap<>();

    ItemSparkBomb() {
        setMaxStackSize(16);
        setCreativeTab(CreativeTabs.tabMisc);
        setUnlocalizedName("uraltezauber.spark_bomb");
        setTextureName("uraltezauber:spark_bomb");
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) {
            return PlayerHandCompat.markClientInteraction(stack, true);
        }
        if (isCoolingDown(player)) {
            return stack;
        }
        SparkBombStats stats = SparkBombStats.base(
            SpellDataManager.current()
                .require(SpellIds.SPARK_BOMB));
        if (!stats.isSupported()) {
            return stack;
        }

        EntitySparkBomb bomb = new EntitySparkBomb(world, player, stats);
        if (!world.spawnEntityInWorld(bomb)) {
            return stack;
        }
        if (!player.capabilities.isCreativeMode) {
            stack.stackSize--;
        }
        nextUseTick.put(player, saturatingAdd(player.ticksExisted, COOLDOWN_TICKS));
        player.swingItem();
        world.playSoundAtEntity(player, "random.bow", 0.5F, 0.4F / (itemRand.nextFloat() * 0.4F + 0.8F));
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
