package org.fentanylsolutions.uraltezauber.common.entity;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.minion.MinionCharms;

import io.netty.buffer.ByteBuf;

/** Bounded, persistent rain of normal owned zombies. No loot or inventory creation. */
public final class EntityZombiePortal extends EntityTimedArea {

    private int nextSpawn = 10, interval = 20, minionLifetime = 600;
    // The summoner's charms when the portal opened: Talisman of Transformation and Cursed Helm
    private boolean husks, caps;

    public EntityZombiePortal(World world) {
        super(world);
        resize();
    }

    @Override
    protected void resize() {
        setSize(8, 2);
    }

    /** Records what the summoner's charms do to the zombies this portal will let through. */
    public void applyCharms(boolean husks, boolean caps) {
        this.husks = husks;
        this.caps = caps;
    }

    public void configure(int interval, int lifetime) {
        this.interval = Math.max(1, Math.min(72000, interval));
        minionLifetime = Math.max(1, Math.min(72000, lifetime));
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (isDead) return;
        if (worldObj.isRemote) {
            UralteZauber.proxy.updateZombiePortal(this);
            return;
        }
        if (remaining(0) <= 10 || nextSpawn-- > 0) return;
        nextSpawn = interval + rand.nextInt(20);
        int owned = 0;
        for (Object candidate : worldObj.loadedEntityList) {
            if (candidate instanceof EntityZombieMinion zombie && !zombie.isDead
                && getSpellOwnerId().equals(zombie.getSpellOwnerId())
                && ++owned >= 128) return;
        }
        EntityZombieMinion zombie = createMinion();
        if (worldObj.spawnEntityInWorld(zombie)) playSound(
            org.fentanylsolutions.uraltezauber.common.compat.etfuturum.EtFuturumAssets.soundOrFallback(
                org.fentanylsolutions.uraltezauber.common.compat.etfuturum.EtFuturumAssets.ELDER_GUARDIAN_DEATH,
                "uraltezauber:entity.zombie_spawner.spawn"),
            1,
            1);
    }

    EntityZombieMinion createMinion() {
        EntityZombieMinion zombie = new EntityZombieMinion(worldObj, getOwnerIdentity(), minionLifetime, power, 1);
        zombie.setFromApocalypse();
        if (husks) zombie.setMinionVariant(EntityZombieMinion.Variant.HUSK);
        else if (caps) MinionCharms.cap(zombie);
        // Spawn wholly below the portal. No invisible depth-writing box which hides unrelated scenery/entities.
        zombie.setLocationAndAngles(
            posX + rand.nextDouble() * .2 - .1,
            posY - zombie.height,
            posZ + rand.nextDouble() * .2 - .1,
            rotationYaw,
            0);
        zombie.rotationYawHead = zombie.prevRotationYawHead = zombie.renderYawOffset = zombie.prevRenderYawOffset = rotationYaw;
        zombie.hurtResistantTime = 30;
        return zombie;
    }

    @Override
    protected void writeConstructToNBT(NBTTagCompound nbt) {
        super.writeConstructToNBT(nbt);
        nbt.setInteger("nextSpawn", nextSpawn);
        nbt.setInteger("interval", interval);
        nbt.setInteger("minionLifetime", minionLifetime);
        nbt.setBoolean("husks", husks);
        nbt.setBoolean("caps", caps);
    }

    @Override
    protected void readConstructFromNBT(NBTTagCompound nbt) {
        super.readConstructFromNBT(nbt);
        configure(nbt.getInteger("interval"), nbt.getInteger("minionLifetime"));
        nextSpawn = Math.max(0, Math.min(72000, nbt.getInteger("nextSpawn")));
        applyCharms(nbt.getBoolean("husks"), nbt.getBoolean("caps"));
    }

    @Override
    protected void writeConstructSpawnData(ByteBuf buf) {
        super.writeConstructSpawnData(buf);
        buf.writeInt(interval);
        buf.writeInt(minionLifetime);
    }

    @Override
    protected void readConstructSpawnData(ByteBuf buf) {
        super.readConstructSpawnData(buf);
        configure(buf.readInt(), buf.readInt());
    }
}
