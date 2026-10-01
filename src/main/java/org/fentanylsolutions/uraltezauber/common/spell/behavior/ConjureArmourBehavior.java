package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagList;

import org.fentanylsolutions.uraltezauber.api.item.ConjuredItemData;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.item.ItemSpectralArmour;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

public final class ConjureArmourBehavior implements SpellBehavior {

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return origin.getCaster() instanceof EntityPlayer && source != SpellCastSource.NPC
            && source != SpellCastSource.DISPENSER;
    }

    @Override
    public boolean cast(SpellCastContext context) {
        if (!(context.getCaster() instanceof EntityPlayer player)) return false;
        long time = context.getWorld()
            .getTotalWorldTime();
        InventoryPlayer inventory = player.inventory;
        boolean changed = false;
        if (player.isSneaking()) {
            for (int i = 0; i < inventory.getSizeInventory(); i++) {
                ItemStack stack = inventory.getStackInSlot(i);
                if (stack != null && stack.getItem() instanceof ItemSpectralArmour)
                    changed |= ConjuredItemData.beginDismissal(stack, time, 8);
            }
            ItemStack carried = inventory.getItemStack();
            if (carried != null && carried.getItem() instanceof ItemSpectralArmour)
                changed |= ConjuredItemData.beginDismissal(carried, time, 8);
        } else {
            int duration = context.getProfile()
                .scale(BuiltInSpellProperties.ITEM_LIFETIME, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
            if (duration <= 0) return false;
            changed = fillEmptySlots(player.inventory, time, duration);
        }
        if (changed) {
            player.inventory.markDirty();
            UralteZauberNetwork.sendSpellEntityEffect(SpellIds.CONJURE_ARMOUR, player);
            SpellBehaviorEffects
                .playSound(context, "uraltezauber:spell.conjure_armour", 1, player.isSneaking() ? 0.8F : 1);
        }
        return changed;
    }

    static boolean fillEmptySlots(InventoryPlayer inventory, long time, int duration) {
        if (duration <= 0) return false;
        boolean changed = false;
        Item[] armour = { ModItems.SPECTRAL_BOOTS, ModItems.SPECTRAL_LEGGINGS, ModItems.SPECTRAL_CHESTPLATE,
            ModItems.SPECTRAL_HELMET };
        for (int slot = 0; slot < 4; slot++) {
            if (inventory.armorInventory[slot] != null || contains(inventory, armour[slot])) continue;
            ItemStack stack = new ItemStack(armour[slot]);
            ConjuredItemData.initialize(stack, time, duration, 1);
            stack.getTagCompound()
                .setTag("ench", new NBTTagList());
            inventory.armorInventory[slot] = stack;
            changed = true;
        }
        return changed;
    }

    private static boolean contains(InventoryPlayer inventory, Item item) {
        for (int i = 0; i < inventory.getSizeInventory(); i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (stack != null && stack.getItem() == item) return true;
        }
        ItemStack cursor = inventory.getItemStack();
        return cursor != null && cursor.getItem() == item;
    }
}
