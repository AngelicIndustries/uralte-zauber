package org.fentanylsolutions.uraltezauber.common.tile;

import java.util.UUID;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.block.ModBlocks;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

/** Lower-half authority: ownership, snapshotted damage, growth, absolute expiry. */
public final class TileEntityThorns extends TileEntityExpiringSpellBlock {

    private UUID owner;
    private float damage = 1;

    public void configure(OwnerIdentity owner, int duration, float damage) {
        this.owner = owner.getId();
        this.damage = Float.isFinite(damage) ? Math.max(0, damage) : 0;
        initialize(duration);
    }

    public static int stage(float age) {
        return Math.max(0, Math.min(7, (int) age / 2));
    }

    @Override
    public void updateEntity() {
        super.updateEntity();
        if (worldObj == null || worldObj.isRemote || worldObj.getBlock(xCoord, yCoord, zCoord) != ModBlocks.THORNS)
            return;
        if (!ModBlocks.THORNS.canBlockStay(worldObj, xCoord, yCoord, zCoord)) {
            removeExpiredBlock();
            return;
        }
        int age = stage(getAgeTicks(0));
        if (worldObj.getBlockMetadata(xCoord, yCoord, zCoord) != age) {
            // Do not notify neighbours while the lower/upper metadata pair is halfway through an update.
            worldObj.setBlockMetadataWithNotify(xCoord, yCoord, zCoord, age, 2);
            worldObj.setBlockMetadataWithNotify(xCoord, yCoord + 1, zCoord, age | 8, 2);
        }
    }

    public boolean affect(EntityLivingBase target) {
        if (owner == null || target == null || !target.isEntityAlive()) return false;
        OwnerIdentity identity = OwnerIdentity.of(owner, worldObj == null ? null : worldObj.func_152378_a(owner));
        if (!SpellDamage.canAffect(identity, target)) return false;
        if (worldObj != null && !worldObj.isRemote && target.ticksExisted % 20 == 0) SpellDamage
            .attackDirectWithoutKnockback(SpellIds.FOREST_OF_THORNS, identity, target, damage, SpellDamageType.MAGIC);
        return true;
    }

    @Override
    protected void removeExpiredBlock() {
        if (worldObj.getBlock(xCoord, yCoord, zCoord) == ModBlocks.THORNS)
            worldObj.setBlockToAir(xCoord, yCoord, zCoord);
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (owner != null) {
            tag.setLong("ownerMost", owner.getMostSignificantBits());
            tag.setLong("ownerLeast", owner.getLeastSignificantBits());
        }
        tag.setFloat("damage", damage);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        owner = tag.hasKey("ownerMost") ? new UUID(tag.getLong("ownerMost"), tag.getLong("ownerLeast")) : null;
        float value = tag.getFloat("damage");
        damage = Float.isFinite(value) ? Math.max(0, value) : 0;
    }
}
