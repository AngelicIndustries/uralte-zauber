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
import org.fentanylsolutions.uraltezauber.common.entity.EntityFirebomb;
import org.fentanylsolutions.uraltezauber.common.spell.FirebombStats;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

/** Standalone official Firebomb consumable. */
public final class ItemFirebomb extends Item {

    public static final int COOLDOWN_TICKS = 20;

    private static final String THROW_SOUND = UralteZauber.MODID + ":entity.firebomb.throw";

    private final Map<EntityPlayer, Integer> nextUseTick = new WeakHashMap<>();

    ItemFirebomb() {
        setMaxStackSize(16);
        setCreativeTab(CreativeTabs.tabMisc);
        setUnlocalizedName("uraltezauber.firebomb");
        setTextureName("uraltezauber:firebomb");
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) {
            return PlayerHandCompat.markClientInteraction(stack, true);
        }
        if (isCoolingDown(player)) {
            return stack;
        }
        FirebombStats stats = FirebombStats.base(
            SpellDataManager.current()
                .require(SpellIds.FIREBOMB));
        if (!stats.isSupported()) {
            return stack;
        }

        EntityFirebomb firebomb = new EntityFirebomb(world, player, stats);
        if (!world.spawnEntityInWorld(firebomb)) {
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
