package org.fentanylsolutions.uraltezauber.common.entity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.spell.DragonBreathStats;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import io.netty.buffer.ByteBuf;

/** Lingering instant-harm cloud, including vanilla's reversed effect on undead. */
public final class EntityDragonBreathCloud extends EntityTimedArea {

    private DragonBreathStats stats = DragonBreathStats.defaults();
    private final Map<UUID, Long> nextApplication = new HashMap<>();

    public EntityDragonBreathCloud(World world) {
        super(world);
        resize();
    }

    public void configure(DragonBreathStats stats) {
        this.stats = stats;
    }

    public double age(float partial) {
        return getLifetime() - remaining(partial);
    }

    public boolean active() {
        return age(0) >= stats.waitTicks();
    }

    public double activeRadius(float partial) {
        return stats.radiusAt(age(partial));
    }

    @Override
    protected void resize() {
        setSize((float) (radius * 2), .5F);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (isDead) return;
        double current = activeRadius(0);
        setSize((float) (current * 2), .5F);
        setPosition(posX, posY, posZ);
        if (worldObj.isRemote || !active() || ticksExisted % 5 != 0) return;
        long now = worldObj.getTotalWorldTime();
        nextApplication.values()
            .removeIf(expiry -> expiry <= now);
        for (Object object : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, boundingBox)) {
            var living = (EntityLivingBase) object;
            double dx = living.posX - posX, dz = living.posZ - posZ;
            if (!living.isEntityAlive() || dx * dx + dz * dz > current * current
                || nextApplication.containsKey(living.getUniqueID())
                || !SpellDamage.canAffect(getOwnerIdentity(), living)) continue;
            if (nextApplication.size() >= 2048) break;
            nextApplication.put(living.getUniqueID(), now + stats.reapplicationDelay());
            if (living.isEntityUndead()) living.heal(stats.undeadHealing());
            else SpellDamage.attackIndirectWithoutKnockback(
                SpellIds.DRAGON_FIREBALL,
                this,
                getOwnerIdentity(),
                living,
                stats.damage(),
                SpellDamageType.MAGIC);
        }
    }

    @Override
    protected void writeConstructToNBT(NBTTagCompound nbt) {
        super.writeConstructToNBT(nbt);
        stats.write(nbt);
    }

    @Override
    protected void readConstructFromNBT(NBTTagCompound nbt) {
        super.readConstructFromNBT(nbt);
        stats = DragonBreathStats.read(nbt);
    }

    @Override
    protected void writeConstructSpawnData(ByteBuf data) {
        super.writeConstructSpawnData(data);
        data.writeInt(stats.duration());
        data.writeInt(stats.waitTicks());
        data.writeDouble(stats.finalRadius());
    }

    @Override
    protected void readConstructSpawnData(ByteBuf data) {
        super.readConstructSpawnData(data);
        stats = new DragonBreathStats(data.readInt(), data.readInt(), 20, radius, data.readDouble(), power, healing);
    }
}
