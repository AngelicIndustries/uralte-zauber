package org.fentanylsolutions.uraltezauber.common.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import io.netty.buffer.ByteBuf;

/** Delayed, one-shot jaws. Warmup and animation share a server-snapshotted start time. */
public final class EntitySpellFangs extends EntityTimedArea {

    private long opensAt;
    private boolean struck, sounded;

    public EntitySpellFangs(World world) {
        super(world);
        resize();
    }

    @Override
    protected void resize() {
        setSize(.5F, .8F);
    }

    public void delay(int ticks) {
        opensAt = worldObj.getTotalWorldTime() + Math.max(0, Math.min(128, ticks));
    }

    public float progress(float partial) {
        return Math.max(0, Math.min(1, (worldObj.getTotalWorldTime() - opensAt + partial) / 20F));
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (isDead) return;
        long age = worldObj.getTotalWorldTime() - opensAt;
        if (worldObj.isRemote) {
            if (age >= 8 && !struck) {
                struck = true;
                for (int i = 0; i < 12; i++) worldObj.spawnParticle(
                    "crit",
                    posX + (rand.nextDouble() - .5) * width,
                    posY + .8 + rand.nextDouble() * .6,
                    posZ + (rand.nextDouble() - .5) * width,
                    (rand.nextDouble() - .5) * .6,
                    .3 + rand.nextDouble() * .3,
                    (rand.nextDouble() - .5) * .6);
            }
        } else {
            if (age >= 0 && !sounded) {
                sounded = true;
                playSound(
                    org.fentanylsolutions.uraltezauber.common.compat.etfuturum.EtFuturumAssets
                        .soundOrFallback("entity.evoker_fangs.attack", "uraltezauber:entity.fangs.attack"),
                    1,
                    .85F + rand.nextFloat() * .2F);
            }
            if (age >= 8 && !struck) {
                struck = true;
                for (Object object : worldObj
                    .getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(.2, 0, .2))) {
                    var living = (EntityLivingBase) object;
                    if (living.isEntityAlive()) SpellDamage.attackIndirectWithoutKnockback(
                        SpellIds.FANGS,
                        this,
                        getOwnerIdentity(),
                        living,
                        power,
                        SpellDamageType.MAGIC);
                }
            }
        }
    }

    @Override
    protected void writeConstructToNBT(NBTTagCompound nbt) {
        super.writeConstructToNBT(nbt);
        nbt.setLong("opensAt", opensAt);
        nbt.setBoolean("struck", struck);
        nbt.setBoolean("sounded", sounded);
    }

    @Override
    protected void readConstructFromNBT(NBTTagCompound nbt) {
        super.readConstructFromNBT(nbt);
        opensAt = nbt.getLong("opensAt");
        struck = nbt.getBoolean("struck");
        sounded = nbt.getBoolean("sounded");
    }

    @Override
    protected void writeConstructSpawnData(ByteBuf data) {
        super.writeConstructSpawnData(data);
        data.writeLong(opensAt);
    }

    @Override
    protected void readConstructSpawnData(ByteBuf data) {
        super.readConstructSpawnData(data);
        opensAt = data.readLong();
    }
}
