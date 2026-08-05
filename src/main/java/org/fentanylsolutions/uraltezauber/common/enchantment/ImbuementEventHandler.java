package org.fentanylsolutions.uraltezauber.common.enchantment;

import java.util.Iterator;
import java.util.UUID;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;

import org.fentanylsolutions.uraltezauber.common.compat.hand.CastingHand;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandCompat;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Enforces expiry and ownership for spell-applied weapon enchantments. */
public final class ImbuementEventHandler {

    public static final ImbuementEventHandler INSTANCE = new ImbuementEventHandler();
    private static final String BOW_DAMAGE_APPLIED_KEY = "uraltezauber:magic_bow_applied";

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        EntityPlayer player = event.player;
        if (event.phase != TickEvent.Phase.END || player.worldObj.isRemote || player.ticksExisted % 20 != 0) {
            return;
        }
        if (sanitizePlayer(player)) {
            sync(player);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onAttackEntity(AttackEntityEvent event) {
        if (!event.entityPlayer.worldObj.isRemote && sanitizeHands(event.entityPlayer)) {
            sync(event.entityPlayer);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onEntityJoinWorld(EntityJoinWorldEvent event) {
        if (event.world.isRemote) {
            return;
        }
        if (event.entity instanceof EntityItem item) {
            ItemImbuementData.stripAll(item.getEntityItem());
            return;
        }
        if (!(event.entity instanceof EntityArrow arrow) || !(arrow.shootingEntity instanceof EntityPlayer player)
            || arrow.getEntityData()
                .getBoolean(BOW_DAMAGE_APPLIED_KEY)) {
            return;
        }
        int level = activeBowLevel(player);
        if (level > 0) {
            arrow.setDamage(ImbuementWeapons.bowDamage(arrow.getDamage(), level));
            arrow.getEntityData()
                .setBoolean(BOW_DAMAGE_APPLIED_KEY, true);
        }
    }

    @SubscribeEvent
    public void onItemToss(ItemTossEvent event) {
        if (!event.player.worldObj.isRemote && event.entityItem != null) {
            ItemImbuementData.stripAll(event.entityItem.getEntityItem());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onLivingDeath(LivingDeathEvent event) {
        if (!event.entityLiving.worldObj.isRemote && event.entityLiving instanceof EntityPlayer player) {
            strip(player.inventory.mainInventory);
            strip(player.inventory.armorInventory);
            ItemImbuementData.stripAll(player.inventory.getItemStack());
            stripOffhand(player);
            player.inventory.markDirty();
        }
    }

    @SubscribeEvent
    public void onLivingDrops(LivingDropsEvent event) {
        if (event.entityLiving.worldObj.isRemote) {
            return;
        }
        Iterator<EntityItem> drops = event.drops.iterator();
        while (drops.hasNext()) {
            EntityItem drop = drops.next();
            if (drop != null) {
                ItemImbuementData.stripAll(drop.getEntityItem());
            }
        }
    }

    public static boolean sanitizePlayer(EntityPlayer player) {
        UUID owner = player.getUniqueID();
        long time = player.worldObj.getTotalWorldTime();
        boolean changed = sanitize(player.inventory.mainInventory, owner, time);
        changed |= sanitize(player.inventory.armorInventory, owner, time);
        changed |= ItemImbuementData.sanitize(player.inventory.getItemStack(), owner, time);
        ItemStack offhand = PlayerHandCompat.getItem(player, CastingHand.OFF_HAND);
        if (offhand != null && offhand != PlayerHandCompat.getItem(player, CastingHand.MAIN_HAND)) {
            changed |= ItemImbuementData.sanitize(offhand, owner, time);
        }
        return changed;
    }

    private static boolean sanitizeHands(EntityPlayer player) {
        UUID owner = player.getUniqueID();
        long time = player.worldObj.getTotalWorldTime();
        boolean changed = ItemImbuementData
            .sanitize(PlayerHandCompat.getItem(player, CastingHand.MAIN_HAND), owner, time);
        changed |= ItemImbuementData.sanitize(PlayerHandCompat.getItem(player, CastingHand.OFF_HAND), owner, time);
        return changed;
    }

    private static int activeBowLevel(EntityPlayer player) {
        UUID owner = player.getUniqueID();
        long time = player.worldObj.getTotalWorldTime();
        ItemStack main = PlayerHandCompat.getItem(player, CastingHand.MAIN_HAND);
        ItemStack off = PlayerHandCompat.getItem(player, CastingHand.OFF_HAND);
        ItemImbuementData.sanitize(main, owner, time);
        ItemImbuementData.sanitize(off, owner, time);
        return Math.max(
            ItemImbuementData.getActiveLevel(main, ImbuementType.MAGIC_BOW, owner, time),
            ItemImbuementData.getActiveLevel(off, ImbuementType.MAGIC_BOW, owner, time));
    }

    private static boolean sanitize(ItemStack[] stacks, UUID owner, long time) {
        boolean changed = false;
        for (ItemStack stack : stacks) {
            changed |= ItemImbuementData.sanitize(stack, owner, time);
        }
        return changed;
    }

    private static void strip(ItemStack[] stacks) {
        for (ItemStack stack : stacks) {
            ItemImbuementData.stripAll(stack);
        }
    }

    private static void stripOffhand(EntityPlayer player) {
        ItemStack offhand = PlayerHandCompat.getItem(player, CastingHand.OFF_HAND);
        if (offhand != null && offhand != PlayerHandCompat.getItem(player, CastingHand.MAIN_HAND)) {
            ItemImbuementData.stripAll(offhand);
        }
    }

    private static void sync(EntityPlayer player) {
        player.inventory.markDirty();
        player.inventoryContainer.detectAndSendChanges();
        if (player.openContainer != player.inventoryContainer) {
            player.openContainer.detectAndSendChanges();
        }
    }

    private ImbuementEventHandler() {}
}
