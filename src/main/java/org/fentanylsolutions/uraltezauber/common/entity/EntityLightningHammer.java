package org.fentanylsolutions.uraltezauber.common.entity;

import java.util.ArrayList;
import java.util.Comparator;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import io.netty.buffer.ByteBuf;

/** Solid falling hammer; its grounded head periodically discharges into nearby enemies. */
public final class EntityLightningHammer extends EntityTimedArea {

    private int attackInterval = 40, maxTargets = 8;
    private boolean expiredEffect;

    public EntityLightningHammer(World world) {
        super(world);
        resize();
        noClip = false;
    }

    public void setAttacks(int interval, int count) {
        if (interval <= 0 || count < 0 || count > 128) throw new IllegalArgumentException("Invalid hammer attacks");
        attackInterval = interval;
        maxTargets = count;
    }

    @Override
    protected void resize() {
        setSize(1, 1.9F);
    }

    @Override
    public boolean canBeCollidedWith() {
        return !isDead;
    }

    @Override
    public AxisAlignedBB getBoundingBox() {
        return boundingBox;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (isDead) return;
        prevPosX = posX;
        prevPosY = posY;
        prevPosZ = posZ;
        motionY -= 0.04;
        // Query the swept volume as well: a fast falling hammer must not tunnel through a short mob.
        AxisAlignedBB swept = boundingBox.addCoord(motionX, motionY, motionZ);
        boolean falling = !onGround;
        moveEntity(motionX, motionY, motionZ);
        motionX *= 0.98;
        motionY *= 0.98;
        motionZ *= 0.98;
        if (worldObj.isRemote) {
            org.fentanylsolutions.uraltezauber.UralteZauber.proxy.spawnHammerParticles(this);
            return;
        }
        var owner = getOwnerIdentity();
        if (falling) for (Object value : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, swept)) {
            EntityLivingBase target = (EntityLivingBase) value;
            SpellDamage.attackIndirect(SpellIds.LIGHTNING_HAMMER, this, this, target, healing, SpellDamageType.SHOCK);
        }
        if (!onGround) return;
        motionX *= 0.7;
        motionZ *= 0.7;
        motionY = 0;
        var targets = new ArrayList<EntityLivingBase>();
        for (Object value : worldObj.getEntitiesWithinAABB(
            EntityLivingBase.class,
            AxisAlignedBB.getBoundingBox(
                posX - radius,
                posY + 1 - radius,
                posZ - radius,
                posX + radius,
                posY + 1 + radius,
                posZ + radius))) {
            EntityLivingBase target = (EntityLivingBase) value;
            if (target.isEntityAlive() && target.getDistanceSq(posX, posY + 1, posZ) <= radius * radius
                && SpellDamage.canAffect(owner, target)) targets.add(target);
        }
        targets.sort(Comparator.comparingDouble(this::getDistanceSqToEntity));
        for (int i = 0; i < Math.min(maxTargets, targets.size()); i++) {
            EntityLivingBase target = targets.get(i);
            if (target.ticksExisted % attackInterval != 0) continue;
            SpellDamage.attackIndirect(SpellIds.LIGHTNING_HAMMER, this, this, target, power, SpellDamageType.SHOCK);
            Vec3 start = Vec3.createVectorHelper(posX, posY + height - 0.1, posZ);
            Vec3 end = Vec3.createVectorHelper(target.posX, target.boundingBox.minY + target.height * 0.5, target.posZ);
            Vec3 delta = start.subtract(end);
            double distance = delta.lengthVector();
            if (distance > 0.001) UralteZauberNetwork.sendSpellRayEffect(
                SpellIds.CHAIN_LIGHTNING,
                new SpellRayTrace(start, delta.normalize(), new MovingObjectPosition(target), distance),
                worldObj.provider.dimensionId);
            target.playSound("uraltezauber:entity.hammer.attack", 1, 1.5F + rand.nextFloat() * 0.4F);
        }
    }

    @Override
    protected void fall(float distance) {
        if (worldObj.isRemote) return;
        if (distance > 10) worldObj
            .addWeatherEffect(EntitySpellLightningBolt.create(worldObj, getOwnerIdentity(), posX, posY, posZ, 5));
        if (distance > 0.1) {
            playSound("uraltezauber:entity.hammer.land", 1, 0.6F);
            UralteZauberNetwork.sendSpellAreaEffect(SpellIds.LIGHTNING_HAMMER, worldObj, posX, posY, posZ, 2);
        }
    }

    @Override
    public void setDead() {
        if (worldObj != null && !worldObj.isRemote && !expiredEffect && ticksExisted > 1) {
            expiredEffect = true;
            playSound("uraltezauber:entity.hammer.explode", 1, 1);
            UralteZauberNetwork.sendSpellAreaEffect(SpellIds.LIGHTNING_HAMMER, worldObj, posX, posY, posZ, 1);
        }
        super.setDead();
    }

    @Override
    protected void writeConstructToNBT(NBTTagCompound nbt) {
        super.writeConstructToNBT(nbt);
        nbt.setInteger("interval", attackInterval);
        nbt.setInteger("maxTargets", maxTargets);
    }

    @Override
    protected void readConstructFromNBT(NBTTagCompound nbt) {
        super.readConstructFromNBT(nbt);
        setAttacks(Math.max(1, nbt.getInteger("interval")), Math.max(0, Math.min(128, nbt.getInteger("maxTargets"))));
    }

    @Override
    protected void writeConstructSpawnData(ByteBuf data) {
        super.writeConstructSpawnData(data);
        data.writeInt(attackInterval);
        data.writeInt(maxTargets);
    }

    @Override
    protected void readConstructSpawnData(ByteBuf data) {
        super.readConstructSpawnData(data);
        setAttacks(Math.max(1, data.readInt()), Math.max(0, Math.min(128, data.readInt())));
    }
}
