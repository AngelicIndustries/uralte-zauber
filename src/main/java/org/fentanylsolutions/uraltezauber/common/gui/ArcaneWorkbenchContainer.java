package org.fentanylsolutions.uraltezauber.common.gui;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.spellbook.SpellBookItem;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.common.tile.TileEntityArcaneWorkbench;

import com.cleanroommc.modularui.screen.ModularContainer;
import com.cleanroommc.modularui.widgets.slot.ModularSlot;
import com.cleanroommc.modularui.widgets.slot.SlotGroup;

final class ArcaneWorkbenchContainer extends ModularContainer {

    private final TileEntityArcaneWorkbench workbench;

    ArcaneWorkbenchContainer(TileEntityArcaneWorkbench workbench) {
        this.workbench = workbench;
    }

    @Override
    protected ItemStack transferItem(ModularSlot fromSlot, ItemStack fromStack) {
        if (fromSlot.getItemHandler() == workbench.getItemHandler()
            || !(fromStack.getItem() instanceof SpellBookItem)) {
            return super.transferItem(fromSlot, fromStack);
        }

        SlotGroup bookGroup = findBookGroup();
        if (bookGroup == null) {
            return super.transferItem(fromSlot, fromStack);
        }
        for (int bookSlot : preferredBookSlotOrder(workbench)) {
            if (bookSlot >= bookGroup.getSlots()
                .size()) {
                continue;
            }
            Slot slot = bookGroup.getSlots()
                .get(bookSlot);
            if (slot instanceof ModularSlot targetSlot) {
                transferIntoEmptySlot(targetSlot, fromStack);
                if (fromStack.stackSize <= 0) {
                    return fromStack;
                }
            }
        }
        return super.transferItem(fromSlot, fromStack);
    }

    static List<Integer> preferredBookSlotOrder(TileEntityArcaneWorkbench workbench) {
        List<Integer> preferred = new ArrayList<>(TileEntityArcaneWorkbench.BOOK_SLOT_COUNT);
        List<Integer> fallback = new ArrayList<>(TileEntityArcaneWorkbench.BOOK_SLOT_COUNT);
        ItemStack wandStack = workbench.getStackInSlot(TileEntityArcaneWorkbench.WAND_SLOT);
        if (wandStack == null || !(wandStack.getItem() instanceof WandItem wand)) {
            return preferred;
        }

        int spellSlotCount = wand.getSpellSlotCount(wandStack);
        if (spellSlotCount <= 0) {
            return preferred;
        }
        List<ResourceLocation> spells = WandData.getSpells(wandStack, spellSlotCount);
        int workbenchSlotCount = Math.min(TileEntityArcaneWorkbench.BOOK_SLOT_COUNT, spellSlotCount);
        for (int slot = 0; slot < workbenchSlotCount; slot++) {
            if (WandData.EMPTY_SPELL.equals(spells.get(slot))) {
                preferred.add(slot);
            } else {
                fallback.add(slot);
            }
        }
        preferred.addAll(fallback);
        return preferred;
    }

    private SlotGroup findBookGroup() {
        for (ModularSlot slot : getShiftClickSlots()) {
            SlotGroup group = slot.getSlotGroup();
            if (group != null && ArcaneWorkbenchGui.BOOK_GROUP.equals(group.getName())) {
                return group;
            }
        }
        return null;
    }

    private static void transferIntoEmptySlot(ModularSlot targetSlot, ItemStack stack) {
        if (stack.stackSize <= 0 || targetSlot.getStack() != null
            || !targetSlot.func_111238_b()
            || !targetSlot.isItemValid(stack)) {
            return;
        }
        int transferred = Math.min(stack.stackSize, targetSlot.getItemStackLimit(stack));
        targetSlot.putStack(stack.splitStack(transferred));
    }
}
