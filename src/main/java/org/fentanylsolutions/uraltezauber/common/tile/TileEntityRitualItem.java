package org.fentanylsolutions.uraltezauber.common.tile;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;

/** Single, manually managed ritual item. No hopper exposure while recipes own the inputs. */
public abstract class TileEntityRitualItem extends TileEntity {

    protected ItemStack stack;

    public ItemStack getStack() {
        return stack == null ? null : stack.copy();
    }

    public void setStack(ItemStack replacement) {
        stack = replacement == null || replacement.stackSize <= 0 ? null : replacement.copy();
        if (stack != null) stack.stackSize = 1;
        changed();
    }

    protected void changed() {
        markDirty();
        if (worldObj != null && !worldObj.isRemote) worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (stack != null) tag.setTag("Item", stack.writeToNBT(new NBTTagCompound()));
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        stack = tag.hasKey("Item", 10) ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag("Item")) : null;
        if (stack != null) stack.stackSize = 1;
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound tag = new NBTTagCompound();
        writeToNBT(tag);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, tag);
    }

    @Override
    public void onDataPacket(NetworkManager manager, S35PacketUpdateTileEntity packet) {
        readFromNBT(packet.func_148857_g());
        worldObj.markBlockRangeForRenderUpdate(xCoord, yCoord, zCoord, xCoord, yCoord, zCoord);
        worldObj.func_147451_t(xCoord, yCoord, zCoord);
    }
}
