package org.fentanylsolutions.uraltezauber.common.item;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.EntityInteractEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import org.fentanylsolutions.uraltezauber.api.item.ConjuredItemData;
import org.fentanylsolutions.uraltezauber.common.compat.hand.CastingHand;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandCompat;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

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

    /**
     * Blocks a player holding a conjured item clicked this tick. Display blocks such as Bibliocraft's sword pedestal
     * and tool rack or Antiquities' pedestal take the held item straight into their inventory, past every slot.
     */
    private final List<Offer> offers = new ArrayList<>();

    /**
     * A listed display block refuses the click outright, on both sides, so nothing flickers onto it. Any other block
     * that took a conjured item hands it back at the end of the tick.
     */
    @SubscribeEvent
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.action != PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK || !holdsConjuredItem(event.entityPlayer)) {
            return;
        }
        if (isDisplayBlock(event.world.getBlock(event.x, event.y, event.z))) {
            // Cancelled, not just denied: the 1.7.10 client ignores a denied block use and would act on its own
            event.setCanceled(true);
            return;
        }
        if (!event.world.isRemote) offers.add(new Offer(event.entityPlayer, event.world, event.x, event.y, event.z));
    }

    /** Whether the config lists the block as one that would put a conjured item on display. */
    static boolean isDisplayBlock(Block block) {
        String name = Block.blockRegistry.getNameForObject(block);
        return name != null && matches(name, GameplayConfig.conjuredItemDisplayBlocks);
    }

    /** Whether a registry name is listed, exactly or under an entry ending in *. */
    static boolean matches(String name, String[] entries) {
        for (String entry : entries) {
            String trimmed = entry.trim();
            if (trimmed.endsWith("*") ? name.startsWith(trimmed.substring(0, trimmed.length() - 1))
                : name.equals(trimmed)) return true;
        }
        return false;
    }

    /** Once the blocks have had their way, any conjured item one took goes back to its caster. */
    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || offers.isEmpty()) {
            return;
        }
        for (Offer offer : offers) {
            reclaim(offer);
        }
        offers.clear();
    }

    /** An item frame would take a conjured item, too. */
    @SubscribeEvent
    public void onEntityInteract(EntityInteractEvent event) {
        if (event.target instanceof EntityItemFrame && holdsConjuredItem(event.entityPlayer)) {
            event.setCanceled(true);
        }
    }

    private static boolean holdsConjuredItem(EntityPlayer player) {
        return ConjuredItemData.isConjuredItem(PlayerHandCompat.getItem(player, CastingHand.MAIN_HAND))
            || ConjuredItemData.isConjuredItem(PlayerHandCompat.getItem(player, CastingHand.OFF_HAND));
    }

    /** Takes conjured items out of the inventories at and around the clicked block, a tall stand's other half too. */
    private static void reclaim(Offer offer) {
        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
            int x = offer.x + dx, y = offer.y + dy, z = offer.z + dz;
            if (!offer.world.blockExists(x, y, z)) continue;
            TileEntity tile = offer.world.getTileEntity(x, y, z);
            if (!(tile instanceof IInventory inventory)) continue;
            boolean taken = false;
            for (int slot = 0; slot < inventory.getSizeInventory(); slot++) {
                ItemStack stack = inventory.getStackInSlot(slot);
                if (!ConjuredItemData.isConjuredItem(stack)) continue;
                inventory.setInventorySlotContents(slot, null);
                taken = true;
                if (!offer.player.isDead && offer.player.worldObj == offer.world) {
                    offer.player.inventory.addItemStackToInventory(stack);
                }
            }
            if (taken) {
                inventory.markDirty();
                offer.world.markBlockForUpdate(x, y, z);
                offer.player.inventory.markDirty();
            }
        }
    }

    private static final class Offer {

        private final EntityPlayer player;
        private final World world;
        private final int x, y, z;

        private Offer(EntityPlayer player, World world, int x, int y, int z) {
            this.player = player;
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
        }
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
