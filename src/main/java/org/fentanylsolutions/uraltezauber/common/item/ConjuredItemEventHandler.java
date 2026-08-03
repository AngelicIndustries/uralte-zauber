package org.fentanylsolutions.uraltezauber.common.item;

import java.util.Iterator;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;

import org.fentanylsolutions.uraltezauber.api.item.ConjuredItemData;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Keeps temporary conjured items confined to their caster's inventory. */
public final class ConjuredItemEventHandler {

    public static final ConjuredItemEventHandler INSTANCE = new ConjuredItemEventHandler();

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        EntityPlayer player = event.player;
        long worldTime = player.worldObj.getTotalWorldTime();
        boolean updatePresentation = player.worldObj.isRemote;
        boolean changed = tick(player.inventory.mainInventory, worldTime, updatePresentation);
        changed |= tick(player.inventory.armorInventory, worldTime, updatePresentation);
        ItemStack carried = player.inventory.getItemStack();
        if (tick(carried, worldTime, updatePresentation)) {
            player.inventory.setItemStack(null);
            changed = true;
        }
        if (changed) {
            player.inventory.markDirty();
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onLivingDeath(LivingDeathEvent event) {
        if (event.entityLiving.worldObj.isRemote || !(event.entityLiving instanceof EntityPlayer player)) {
            return;
        }
        clear(player.inventory.mainInventory);
        clear(player.inventory.armorInventory);
        if (ConjuredItemData.isConjuredItem(player.inventory.getItemStack())) {
            player.inventory.setItemStack(null);
        }
        player.inventory.markDirty();
    }

    @SubscribeEvent
    public void onLivingDrops(LivingDropsEvent event) {
        Iterator<EntityItem> drops = event.drops.iterator();
        while (drops.hasNext()) {
            EntityItem entity = drops.next();
            if (entity != null && ConjuredItemData.isConjuredItem(entity.getEntityItem())) {
                entity.setDead();
                drops.remove();
            }
        }
    }

    @SubscribeEvent
    public void onItemToss(ItemTossEvent event) {
        ItemStack stack = event.entityItem == null ? null : event.entityItem.getEntityItem();
        if (!ConjuredItemData.isConjuredItem(stack)) {
            return;
        }
        event.setCanceled(true);
        event.entityItem.setDead();
        event.player.inventory.addItemStackToInventory(stack);
        event.player.inventory.markDirty();
    }

    @SubscribeEvent
    public void onEntityJoinWorld(EntityJoinWorldEvent event) {
        if (event.entity instanceof EntityItem item && ConjuredItemData.isConjuredItem(item.getEntityItem())) {
            event.setCanceled(true);
            item.setDead();
        }
    }

    private static void clear(ItemStack[] inventory) {
        for (int slot = 0; slot < inventory.length; slot++) {
            if (ConjuredItemData.isConjuredItem(inventory[slot])) {
                inventory[slot] = null;
            }
        }
    }

    private static boolean tick(ItemStack[] inventory, long worldTime, boolean updatePresentation) {
        boolean changed = false;
        for (int slot = 0; slot < inventory.length; slot++) {
            if (tick(inventory[slot], worldTime, updatePresentation)) {
                inventory[slot] = null;
                changed = true;
            }
        }
        return changed;
    }

    private static boolean tick(ItemStack stack, long worldTime, boolean updatePresentation) {
        if (!ConjuredItemData.isConjuredItem(stack) || !ConjuredItemData.isInitialized(stack)) {
            return false;
        }
        int duration = ConjuredItemData.getDuration(stack, 1);
        if (updatePresentation) {
            stack.setItemDamage(ConjuredItemData.getConsumedLifetime(stack, worldTime, duration));
        }
        return ConjuredItemData.hasExpired(stack, worldTime, duration);
    }

    private ConjuredItemEventHandler() {}
}
