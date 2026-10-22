package org.fentanylsolutions.uraltezauber.common.entity;

import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;

import io.netty.buffer.ByteBuf;

/** Persistent, settling remains of a disintegrated creature. Contact burns enemies, never the owner or allies. */
public final class EntityEmber extends EntityTimedArea {

    private int burnSeconds = 10;

    public EntityEmber(World world) {
        super(world);
        noClip = false;
        resize();
    }

    @Override
    protected void resize() {
        setSize(.1F, .1F);
    }

    public void configure(OwnerIdentity owner, double x, double y, double z, int lifetime, int burn) {
        if (lifetime <= 0 || lifetime > 72000 || burn < 0 || burn > 3600)
            throw new IllegalArgumentException("Invalid ember lifetime or burn");
        initialize(owner, x, y, z, lifetime, 1, 0, 0);
        burnSeconds = burn;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void onUpdate() {
        super.onUpdate();
        if (isDead) return;
        prevPosX = posX;
        prevPosY = posY;
        prevPosZ = posZ;
        motionY -= .03;
        moveEntity(motionX, motionY, motionZ);
        motionX *= onGround ? .5 : .99;
        motionZ *= onGround ? .5 : .99;
        motionY = onGround ? 0 : motionY * .99;
        if (worldObj.isRemote) {
            if (rand.nextFloat() < Math.min(1, remaining(0) / 300F))
                worldObj.spawnParticle("smoke", posX, posY + .05, posZ, 0, .01, 0);
        } else {
            List<EntityLivingBase> targets = worldObj
                .getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(.025, .025, .025));
            for (EntityLivingBase target : targets) if (burnSeconds > 0 && target.isEntityAlive()
                && SpellDamage.canAffect(getOwnerIdentity(), target)
                && !SpellDamage.isImmune(SpellDamageType.FIRE, target)) target.setFire(burnSeconds);
        }
    }

    @Override
    protected void fall(float distance) {}

    @Override
    protected void writeConstructToNBT(NBTTagCompound tag) {
        super.writeConstructToNBT(tag);
        tag.setInteger("burnSeconds", burnSeconds);
    }

    @Override
    protected void readConstructFromNBT(NBTTagCompound tag) {
        super.readConstructFromNBT(tag);
        readBurn(tag.getInteger("burnSeconds"));
    }

    @Override
    protected void writeConstructSpawnData(ByteBuf buffer) {
        super.writeConstructSpawnData(buffer);
        buffer.writeInt(burnSeconds);
    }

    @Override
    protected void readConstructSpawnData(ByteBuf buffer) {
        super.readConstructSpawnData(buffer);
        readBurn(buffer.readInt());
    }

    private void readBurn(int burn) {
        if (burn < 0 || burn > 3600) setDead();
        else burnSeconds = burn;
    }
}
