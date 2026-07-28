package org.fentanylsolutions.uraltezauber.common.gui;

import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.common.tile.TileEntityArcaneWorkbench;

import com.cleanroommc.modularui.utils.item.IItemHandlerModifiable;
import com.cleanroommc.modularui.utils.item.ItemHandlerHelper;

public final class ArcaneWorkbenchItemHandler implements IItemHandlerModifiable {

    private final TileEntityArcaneWorkbench workbench;

    public ArcaneWorkbenchItemHandler(TileEntityArcaneWorkbench workbench) {
        this.workbench = workbench;
    }

    @Override
    public int getSlots() {
        return workbench.getSizeInventory();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        validateSlot(slot);
        return workbench.getStackInSlot(slot);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        validateSlot(slot);
        if (stack == null || stack.stackSize <= 0 || !isItemValid(slot, stack)) {
            return stack;
        }

        ItemStack existing = workbench.getStackInSlot(slot);
        if (existing != null && !ItemHandlerHelper.canItemStacksStack(existing, stack)) {
            return stack;
        }
        int limit = Math.min(getSlotLimit(slot), stack.getMaxStackSize());
        int space = limit - (existing == null ? 0 : existing.stackSize);
        if (space <= 0) {
            return stack;
        }

        int inserted = Math.min(space, stack.stackSize);
        if (!simulate) {
            if (existing == null) {
                ItemStack replacement = stack.copy();
                replacement.stackSize = inserted;
                workbench.setInventorySlotContents(slot, replacement);
            } else {
                ItemStack replacement = existing.copy();
                replacement.stackSize += inserted;
                workbench.setInventorySlotContents(slot, replacement);
            }
        }
        if (inserted == stack.stackSize) {
            return null;
        }
        ItemStack remainder = stack.copy();
        remainder.stackSize -= inserted;
        return remainder;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        validateSlot(slot);
        ItemStack existing = workbench.getStackInSlot(slot);
        if (existing == null || amount <= 0) {
            return null;
        }
        int extracted = Math.min(amount, Math.min(existing.stackSize, existing.getMaxStackSize()));
        if (simulate) {
            ItemStack result = existing.copy();
            result.stackSize = extracted;
            return result;
        }
        return workbench.decrStackSize(slot, extracted);
    }

    @Override
    public int getSlotLimit(int slot) {
        validateSlot(slot);
        return workbench.getSlotLimit(slot);
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        validateSlot(slot);
        return workbench.isItemValidForSlot(slot, stack);
    }

    @Override
    public void setStackInSlot(int slot, ItemStack stack) {
        validateSlot(slot);
        workbench.setInventorySlotContents(slot, stack);
    }

    @Override
    public boolean isSlotFromInventory(int slot, IInventory inventory, int inventorySlot) {
        validateSlot(slot);
        return inventory == workbench && inventorySlot == slot;
    }

    private void validateSlot(int slot) {
        if (slot < 0 || slot >= getSlots()) {
            throw new IndexOutOfBoundsException("Arcane Workbench slot out of range: " + slot);
        }
    }
}
