package org.fentanylsolutions.uraltezauber.common.tile;

import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.ForgeDirection;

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

    public ForgeDirection attachmentFace() {
        int metadata = getBlockMetadata();
        return metadata >= 2 && metadata <= 5 ? ForgeDirection.getOrientation(metadata) : ForgeDirection.UP;
    }

    public double flameX() {
        return xCoord + .5 - attachmentFace().offsetX * 3 / 16.0;
    }

    public double flameY() {
        return yCoord + (attachmentFace() == ForgeDirection.UP ? .6 : .625);
    }

    public double flameZ() {
        return zCoord + .5 - attachmentFace().offsetZ * 3 / 16.0;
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
