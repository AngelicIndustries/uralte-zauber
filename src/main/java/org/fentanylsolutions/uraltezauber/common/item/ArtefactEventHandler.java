package org.fentanylsolutions.uraltezauber.common.item;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.artefact.ArtefactAccess;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Player-scoped artefact effects, independent of individual Baubles item callbacks. */
public final class ArtefactEventHandler {

    public static final ArtefactEventHandler INSTANCE = new ArtefactEventHandler();
    private static final int CONDENSING_INTERVAL = 150;

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        EntityPlayer player = event.player;
        if (event.phase != TickEvent.Phase.START || player.worldObj.isRemote
            || !player.isEntityAlive()
            || !GameplayConfig.enableRingOfCondensing
            || player.ticksExisted % CONDENSING_INTERVAL != 0) {
            return;
        }
        // Query Baubles only on recharge ticks. Two equipped copies grant two mana, not two inventory passes.
        int rings = ArtefactAccess.getActiveCount(player, ModItems.RING_CONDENSING);
        if (rechargeHotbar(player.inventory.mainInventory, rings)) {
            // Normal container synchronization carries the changed wand NBT to the client.
            player.inventory.markDirty();
        }
    }

    static boolean rechargeHotbar(ItemStack[] inventory, int amount) {
        if (amount <= 0) {
            return false;
        }
        boolean changed = false;
        for (int slot = 0; slot < Math.min(9, inventory.length); slot++) {
            ItemStack stack = inventory[slot];
            if (stack == null || stack.stackSize <= 0 || !(stack.getItem() instanceof WandItem wand)) {
                continue;
            }
            int mana = wand.getMana(stack);
            int capacity = wand.getManaCapacity(stack);
            if (mana < capacity) {
                wand.setMana(stack, mana + Math.min(amount, capacity - mana));
                changed = true;
            }
        }
        return changed;
    }

    private ArtefactEventHandler() {}
}
