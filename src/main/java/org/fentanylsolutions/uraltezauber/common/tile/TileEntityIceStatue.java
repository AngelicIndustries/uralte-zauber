package org.fentanylsolutions.uraltezauber.common.tile;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.block.ModBlocks;

/** One-shot migration reader for the discarded pre-release block-statue format. */
public final class TileEntityIceStatue extends TileEntity {

    private int part;
    private int parts = 1;
    private int rootY;
    private String entityName;
    private NBTTagCompound entityData;
    private float headYaw;
    private float bodyYaw;
    private boolean migrating;

    @Override
    public void updateEntity() {
        if (worldObj != null && !worldObj.isRemote) {
            migrateImmediately();
        }
    }

    public void migrateImmediately() {
        if (worldObj == null || worldObj.isRemote || migrating) {
            return;
        }
        TileEntityIceStatue root = root();
        if (root != null && root != this) {
            root.migrateImmediately();
            return;
        }
        migrating = true;
        if (part == 0 && entityName != null && entityData != null) {
            Entity restored = EntityList.createEntityByName(entityName, worldObj);
            if (restored instanceof EntityLiving living) {
                living.readFromNBT((NBTTagCompound) entityData.copy());
                living.isDead = false;
                living.setPosition(xCoord + 0.5, yCoord, zCoord + 0.5);
                living.prevPosX = living.posX;
                living.prevPosY = living.posY;
                living.prevPosZ = living.posZ;
                living.rotationYawHead = living.prevRotationYawHead = headYaw;
                living.renderYawOffset = living.prevRenderYawOffset = bodyYaw;
                if (!worldObj.spawnEntityInWorld(living)) {
                    UralteZauber.LOG.error("Unable to restore legacy frozen entity {}", entityName);
                }
            } else {
                UralteZauber.LOG.error("Unable to reconstruct legacy frozen entity type {}", entityName);
            }
        }
        removeSegments();
    }

    private TileEntityIceStatue root() {
        if (part == 0) {
            return this;
        }
        TileEntity tile = worldObj.getTileEntity(xCoord, rootY, zCoord);
        return tile instanceof TileEntityIceStatue statue && statue.part == 0 ? statue : null;
    }

    private void removeSegments() {
        int firstY = part == 0 ? rootY : yCoord;
        int count = part == 0 ? Math.max(1, Math.min(3, parts)) : 1;
        for (int offset = count - 1; offset >= 0; offset--) {
            int y = firstY + offset;
            if (worldObj.getBlock(xCoord, y, zCoord) == ModBlocks.LEGACY_ICE_STATUE) {
                worldObj.setBlockToAir(xCoord, y, zCoord);
            }
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        part = compound.getInteger("part");
        parts = compound.getInteger("parts");
        rootY = compound.getInteger("rootY");
        entityName = compound.hasKey("entityName") ? compound.getString("entityName") : null;
        entityData = compound.hasKey("entity") ? compound.getCompoundTag("entity") : null;
        headYaw = compound.getFloat("headYaw");
        bodyYaw = compound.getFloat("bodyYaw");
    }

    @Override
    public void writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setInteger("v", 1);
        compound.setInteger("part", part);
        compound.setInteger("parts", parts);
        compound.setInteger("rootY", rootY);
        if (entityName != null && entityData != null) {
            compound.setString("entityName", entityName);
            compound.setTag("entity", entityData.copy());
            compound.setFloat("headYaw", headYaw);
            compound.setFloat("bodyYaw", bodyYaw);
        }
    }
}
