package org.fentanylsolutions.uraltezauber.common.entity;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

/** Normal ballistic arrows, with persistent protection identity and no recoverable items. */
public final class EntityRainArrow extends EntitySkeletonMinionArrow {

    private long expiresAt;

    public EntityRainArrow(World world) {
        super(world);
    }

    public EntityRainArrow(World world, OwnerIdentity owner, double damage) {
        this(world);
        setOwner(owner);
        shootingEntity = owner.getEntity();
        setDamage(damage);
        expiresAt = world.getTotalWorldTime() + 600;
    }

    @Override
    protected ResourceLocation damageSpellId() {
        return SpellIds.ARROW_RAIN;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!worldObj.isRemote && worldObj.getTotalWorldTime() >= expiresAt) setDead();
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setLong("expiresAt", expiresAt);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        expiresAt = nbt.getLong("expiresAt");
    }
}
