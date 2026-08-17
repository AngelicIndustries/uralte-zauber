package org.fentanylsolutions.uraltezauber.common.entity;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.spell.LightningDiscStats;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import io.netty.buffer.ByteBuf;

/** Original wide, spinning, entity-piercing Lightning Disc projectile. */
public final class EntityLightningDisc extends EntityMagicProjectile {

    public static final int LIFETIME = 30;
    public static final int SEEKING_TIME = 15;

    private static final int TARGET_WATCHER = 20;
    private static final double LAUNCH_Y_OFFSET = 0.1;
    private static final String DAMAGE_KEY = "damage";
    private static final String SEEKING_STRENGTH_KEY = "seekingStrength";
    private static final String HIT_SOUND = UralteZauber.MODID + ":entity.lightning_disc.hit";

    private float damage = 12;
    private float seekingStrength = 5;

    public EntityLightningDisc(World world) {
        super(world);
        initializeBounds();
    }

    public EntityLightningDisc(World world, EntityLivingBase caster, LightningDiscStats stats) {
        super(world, caster);
        initializeBounds();
        setPosition(caster.posX, caster.posY + caster.getEyeHeight() - LAUNCH_Y_OFFSET, caster.posZ);
        setStats(stats);
    }

    EntityLightningDisc(World world, EntityLivingBase caster, float damage, float seekingStrength) {
        super(world, caster);
        initializeBounds();
        this.damage = requireNonNegativeFinite(damage, DAMAGE_KEY);
        this.seekingStrength = requireNonNegativeFinite(seekingStrength, SEEKING_STRENGTH_KEY);
    }

    public EntityLightningDisc(World world, OwnerIdentity owner, double x, double y, double z,
        LightningDiscStats stats) {
        super(world, owner, x, y, z);
        initializeBounds();
        setStats(stats);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(TARGET_WATCHER, Integer.valueOf(-1));
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (isDead) {
            return;
        }
        updateSeeking();
        if (worldObj.isRemote) {
            UralteZauber.proxy.spawnLightningDiscTrail(this);
        }
        // EntityThrowable applies 0.99 air drag; the original disc cancels it so range remains distance/time.
        motionX /= 0.99;
        motionY /= 0.99;
        motionZ /= 0.99;
    }

    @Override
    protected float getGravityVelocity() {
        return 0;
    }

    @Override
    protected int getLifetime() {
        return LIFETIME;
    }

    @Override
    protected void onImpact(MovingObjectPosition impact) {
        if (!worldObj.isRemote) {
            if (impact.entityHit != null) {
                SpellDamage.attackIndirectProjectile(
                    SpellIds.LIGHTNING_DISC,
                    this,
                    this,
                    impact.entityHit,
                    damage,
                    SpellDamageType.SHOCK);
            }
            playSound(HIT_SOUND, 1, 1.2F / (rand.nextFloat() * 0.2F + 0.9F));
        }
        if (stopsOnImpact(impact)) {
            setDead();
        }
    }

    static boolean stopsOnImpact(MovingObjectPosition impact) {
        return impact.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK;
    }

    @Override
    public boolean canRenderOnFire() {
        return false;
    }

    @SuppressWarnings("unchecked")
    private EntityLivingBase acquireSeekingTarget() {
        Vec3 origin = Vec3.createVectorHelper(posX, posY, posZ);
        Vec3 projectedEnd = origin.addVector(motionX * SEEKING_TIME, motionY * SEEKING_TIME, motionZ * SEEKING_TIME);
        double searchPadding = 1 + seekingStrength;
        AxisAlignedBB search = AxisAlignedBB
            .getBoundingBox(
                Math.min(origin.xCoord, projectedEnd.xCoord),
                Math.min(origin.yCoord, projectedEnd.yCoord),
                Math.min(origin.zCoord, projectedEnd.zCoord),
                Math.max(origin.xCoord, projectedEnd.xCoord),
                Math.max(origin.yCoord, projectedEnd.yCoord),
                Math.max(origin.zCoord, projectedEnd.zCoord))
            .expand(searchPadding, searchPadding, searchPadding);
        List<EntityLivingBase> candidates = worldObj.getEntitiesWithinAABB(EntityLivingBase.class, search);

        MovingObjectPosition blockHit = worldObj.func_147447_a(copy(origin), copy(projectedEnd), false, true, false);
        Vec3 clippedEnd = blockHit == null ? projectedEnd : blockHit.hitVec;
        EntityLivingBase target = EntityHomingSpark.nearestTarget(origin, clippedEnd, candidates, seekingStrength);
        return target != null && SpellDamage.canAffect(this, target) ? target : null;
    }

    private void updateSeeking() {
        if (seekingStrength <= 0) {
            return;
        }
        EntityLivingBase target;
        if (worldObj.isRemote) {
            Entity watchedTarget = worldObj.getEntityByID(getSeekingTargetId());
            target = watchedTarget instanceof EntityLivingBase ? (EntityLivingBase) watchedTarget : null;
        } else {
            target = acquireSeekingTarget();
            int targetId = target == null ? -1 : target.getEntityId();
            if (targetId != getSeekingTargetId()) {
                dataWatcher.updateObject(TARGET_WATCHER, Integer.valueOf(targetId));
            }
        }
        if (target == null || target.isDead || target.deathTime > 0) {
            return;
        }
        Vec3 velocity = Vec3.createVectorHelper(motionX, motionY, motionZ);
        Vec3 offset = Vec3
            .createVectorHelper(target.posX - posX, target.posY + target.height / 2 - posY, target.posZ - posZ);
        Vec3 guided = EntityHomingSpark.guidedVelocity(velocity, offset);
        motionX = guided.xCoord;
        motionY = guided.yCoord;
        motionZ = guided.zCoord;
    }

    private void initializeBounds() {
        setSize(2, 0.5F);
    }

    private void setStats(LightningDiscStats stats) {
        damage = requireNonNegativeFinite((float) stats.getDamage(), DAMAGE_KEY);
        seekingStrength = requireNonNegativeFinite((float) stats.getSeekingStrength(), SEEKING_STRENGTH_KEY);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setFloat(DAMAGE_KEY, damage);
        compound.setFloat(SEEKING_STRENGTH_KEY, seekingStrength);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        damage = requireNonNegativeFinite(compound.getFloat(DAMAGE_KEY), DAMAGE_KEY);
        seekingStrength = requireNonNegativeFinite(compound.getFloat(SEEKING_STRENGTH_KEY), SEEKING_STRENGTH_KEY);
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        super.writeSpawnData(buffer);
        buffer.writeFloat(damage);
        buffer.writeFloat(seekingStrength);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        super.readSpawnData(buffer);
        damage = requireNonNegativeFinite(buffer.readFloat(), DAMAGE_KEY);
        seekingStrength = requireNonNegativeFinite(buffer.readFloat(), SEEKING_STRENGTH_KEY);
    }

    public float getSpellDamage() {
        return damage;
    }

    public float getSeekingStrength() {
        return seekingStrength;
    }

    public int getSeekingTargetId() {
        return dataWatcher.getWatchableObjectInt(TARGET_WATCHER);
    }

    private static Vec3 copy(Vec3 vector) {
        return Vec3.createVectorHelper(vector.xCoord, vector.yCoord, vector.zCoord);
    }
}
