package org.fentanylsolutions.uraltezauber.common.wand;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import org.fentanylsolutions.uraltezauber.api.artefact.ArtefactAccess;
import org.fentanylsolutions.uraltezauber.api.damage.ISpellDamageSource;
import org.fentanylsolutions.uraltezauber.api.wand.BuiltInWandUpgrades;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.api.wand.WandUpgradeData;
import org.fentanylsolutions.uraltezauber.common.compat.hand.CastingHand;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandCompat;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

public final class WandUpgradeEventHandler {

    public static final WandUpgradeEventHandler INSTANCE = new WandUpgradeEventHandler();

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onLivingDeath(LivingDeathEvent event) {
        if (event.entityLiving.worldObj.isRemote || !(event.source.getEntity() instanceof EntityPlayer player)) {
            return;
        }
        for (int slot : prioritisedHotbarSlots(player)) {
            ItemStack stack = player.inventory.getStackInSlot(slot);
            if (stack == null || !(stack.getItem() instanceof WandItem wand)) {
                continue;
            }
            int level = WandUpgradeData.getLevel(stack, BuiltInWandUpgrades.SIPHON);
            int capacity = wand.getManaCapacity(stack);
            int mana = WandData.getMana(stack, capacity);
            if (level <= 0 || mana >= capacity) {
                continue;
            }
            int base = GameplayConfig.siphonManaPerLevel;
            long restored = (long) base * level + (base > 0 ? player.worldObj.rand.nextInt(base) : 0);
            int amount = siphonAmount(restored, ArtefactAccess.isActive(player, ModItems.RING_SIPHONING));
            WandData.setMana(
                stack,
                capacity,
                wand.getSpellSlotCount(stack),
                amount >= capacity - mana ? capacity : mana + amount);
            player.inventory.markDirty();
            return;
        }
    }

    static int siphonAmount(long base, boolean ringActive) {
        // Original truncates after a single 30% bonus; duplicate siphoning rings do not stack.
        double amount = base * (ringActive ? 1.3 : 1);
        return amount >= Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) Math.max(0, amount);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onLivingHurt(LivingHurtEvent event) {
        if (event.entityLiving.worldObj.isRemote || event.source instanceof ISpellDamageSource
            || !(event.source.getEntity() instanceof EntityPlayer player)
            || event.source.getSourceOfDamage() != player) {
            return;
        }
        ItemStack stack = player.getHeldItem();
        if (stack == null || !(stack.getItem() instanceof WandItem wand)) {
            return;
        }
        int level = WandUpgradeData.getLevel(stack, BuiltInWandUpgrades.MELEE);
        int capacity = wand.getManaCapacity(stack);
        int mana = WandData.getMana(stack, capacity);
        if (level <= 0 || mana <= 0) {
            return;
        }

        double bonus = level * GameplayConfig.meleeDamagePerLevel;
        event.ammount = bonus >= Float.MAX_VALUE - event.ammount ? Float.MAX_VALUE : event.ammount + (float) bonus;
        if (!player.capabilities.isCreativeMode) {
            long cost = (long) level * GameplayConfig.meleeManaCostPerLevel;
            int remaining = cost >= mana ? 0 : mana - (int) cost;
            WandData.setMana(stack, capacity, wand.getSpellSlotCount(stack), remaining);
            player.inventory.markDirty();
        }
        player.worldObj.playSoundAtEntity(player, "uraltezauber:item.wand.melee", 0.75F, 1);
    }

    private static int[] prioritisedHotbarSlots(EntityPlayer player) {
        int selected = PlayerHandCompat.getSlot(player, CastingHand.MAIN_HAND);
        if (selected < 0 || selected >= 9) {
            selected = 0;
        }
        int offhand = PlayerHandCompat.getSlot(player, CastingHand.OFF_HAND);
        int[] slots = new int[offhand >= 0 ? 10 : 9];
        slots[0] = selected;
        int index = 1;
        if (offhand >= 0) {
            slots[index++] = offhand;
        }
        for (int slot = 0; slot < 9; slot++) {
            if (slot != selected) {
                slots[index++] = slot;
            }
        }
        return slots;
    }

    private WandUpgradeEventHandler() {}
}
