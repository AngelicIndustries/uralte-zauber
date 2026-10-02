package org.fentanylsolutions.uraltezauber.common.tile;

import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.common.item.ItemSpectralDust;

public final class TileEntityReceptacle extends TileEntityRitualItem {

    @Override
    public boolean canUpdate() {
        return false;
    }

    public SpellElement getElement() {
        return ItemSpectralDust.elementOf(stack);
    }

    @Override
    public void setStack(ItemStack replacement) {
        if (replacement != null && ItemSpectralDust.elementOf(replacement) == null) return;
        super.setStack(replacement);
        if (worldObj != null && !worldObj.isRemote) {
            worldObj.func_147451_t(xCoord, yCoord, zCoord);
            worldObj.notifyBlocksOfNeighborChange(xCoord, yCoord, zCoord, getBlockType());
        }
    }
}
