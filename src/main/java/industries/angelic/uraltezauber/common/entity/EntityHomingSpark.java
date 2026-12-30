package industries.angelic.uraltezauber.common.entity;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.damage.SpellDamageType;
import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.spell.HomingSparkStats;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import io.netty.buffer.ByteBuf;

/** Official Homing Spark projectile with synchronized client-side steering prediction. */
public final class EntityHomingSpark extends EntityMagicProjectile {

    public static final int LIFETIME = 50;
    public static final int SEEKING_TIME = 15;

    private static final int TARGET_WATCHER = 20;
    private static final byte IMPACT_STATUS = 42;
    private static final double LAUNCH_Y_OFFSET = 0.1;
    private static final String DAMAGE_KEY = "damage";
    private static final String SEEKING_STRENGTH_KEY = "seekingStrength";
    private static final String HIT_SOUND = UralteZauber.MODID + ":entity.homing_spark.hit";

    private float damage = 6;
    private float seekingStrength = 5;

    public EntityHomingSpark(World world) {
        super(world);
    }

    public EntityHomingSpark(World world, EntityLivingBase caster, HomingSparkStats stats) {
        super(world, caster);
        setPosition(caster.posX, caster.posY + caster.getEyeHeight() - LAUNCH_Y_OFFSET, caster.posZ);
        setStats(stats);
    }

    EntityHomingSpark(World world, EntityLivingBase caster, float damage, float seekingStrength) {
        super(world, caster);
        this.damage = requireNonNegativeFinite(damage, DAMAGE_KEY);
        this.seekingStrength = requireNonNegativeFinite(seekingStrength, SEEKING_STRENGTH_KEY);
    }

    public EntityHomingSpark(World world, OwnerIdentity owner, double x, double y, double z, HomingSparkStats stats) {
        super(world, owner, x, y, z);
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
        if (!isDead && worldObj.isRemote) UralteZauber.proxy.spawnHomingSparkTrail(this);
        if (isDead || seekingStrength <= 0) {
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
        if (target != null && !target.isDead && target.deathTime <= 0) {
            applyGuidance(target);
        }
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
        if (worldObj.isRemote) {
            return;
        }
        if (impact.entityHit != null) {
            SpellDamage.attackIndirectProjectile(
                SpellIds.HOMING_SPARK,
                this,
                this,
                impact.entityHit,
                damage,
                SpellDamageType.SHOCK);
        }
        playSound(HIT_SOUND, 1, 1.2F / (rand.nextFloat() * 0.2F + 0.9F));
        worldObj.setEntityState(this, IMPACT_STATUS);
        setDead();
    }

    @Override
    public void handleHealthUpdate(byte status) {
        if (status == IMPACT_STATUS) {
            UralteZauber.proxy.spawnHomingSparkImpact(this);
            return;
        }
        super.handleHealthUpdate(status);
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
        return EntityHomingSpark.nearestTarget(
            origin,
            clippedEnd,
            candidates,
            seekingStrength,
            candidate -> SpellDamage.canAffect(this, candidate));
    }

    static EntityLivingBase nearestTarget(Vec3 origin, Vec3 end, Iterable<? extends EntityLivingBase> candidates,
        float seekingStrength) {
        return nearestTarget(origin, end, candidates, seekingStrength, target -> true);
    }

    static EntityLivingBase nearestTarget(Vec3 origin, Vec3 end, Iterable<? extends EntityLivingBase> candidates,
        float seekingStrength, java.util.function.Predicate<EntityLivingBase> allowed) {
        EntityLivingBase closest = null;
        double closestDistance = origin.distanceTo(end);
        for (EntityLivingBase candidate : candidates) {
            if (candidate == null || candidate.isDead || candidate.deathTime > 0 || candidate.boundingBox == null) {
                continue;
            }
            double expansion = candidate.getCollisionBorderSize() + seekingStrength;
            AxisAlignedBB bounds = candidate.boundingBox.expand(expansion, expansion, expansion);
            MovingObjectPosition intercept = bounds.isVecInside(origin) ? new MovingObjectPosition(candidate, origin)
                : bounds.calculateIntercept(origin, end);
            if (intercept == null || intercept.hitVec == null) {
                continue;
            }
            double distance = origin.distanceTo(intercept.hitVec);
            if (distance < closestDistance && allowed.test(candidate)) {
                closest = candidate;
                closestDistance = distance;
            }
        }
        return closest;
    }

    private void applyGuidance(EntityLivingBase target) {
        Vec3 velocity = Vec3.createVectorHelper(motionX, motionY, motionZ);
        Vec3 offset = Vec3
            .createVectorHelper(target.posX - posX, target.posY + target.height / 2 - posY, target.posZ - posZ);
        Vec3 guided = guidedVelocity(velocity, offset);
        motionX = guided.xCoord;
        motionY = guided.yCoord;
        motionZ = guided.zCoord;
    }

    static Vec3 guidedVelocity(Vec3 velocity, Vec3 targetOffset) {
        double speed = velocity.lengthVector();
        double targetDistance = targetOffset.lengthVector();
        if (speed <= 0 || targetDistance <= 0 || !Double.isFinite(speed) || !Double.isFinite(targetDistance)) {
            return velocity;
        }
        Vec3 desired = Vec3.createVectorHelper(
            targetOffset.xCoord / targetDistance * speed,
            targetOffset.yCoord / targetDistance * speed,
            targetOffset.zCoord / targetDistance * speed);
        return Vec3.createVectorHelper(
            velocity.xCoord + 2 * (desired.xCoord - velocity.xCoord) / SEEKING_TIME,
            velocity.yCoord + 2 * (desired.yCoord - velocity.yCoord) / SEEKING_TIME,
            velocity.zCoord + 2 * (desired.zCoord - velocity.zCoord) / SEEKING_TIME);
    }

    private void setStats(HomingSparkStats stats) {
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
