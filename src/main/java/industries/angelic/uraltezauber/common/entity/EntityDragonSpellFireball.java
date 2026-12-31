package industries.angelic.uraltezauber.common.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.spell.DragonBreathStats;
import io.netty.buffer.ByteBuf;

/** Accelerating, non-deflectable dragon projectile. Its impact leaves breath, not an explosion. */
public final class EntityDragonSpellFireball extends EntityMagicProjectile {

    /** Ticks it flies before it is gone. */
    public static final int LIFETIME = 600;

    private double accelerationX, accelerationY, accelerationZ;
    private long expiresAt;
    private DragonBreathStats stats = DragonBreathStats.defaults();

    public EntityDragonSpellFireball(World world) {
        super(world);
        setSize(1, 1);
    }

    public EntityDragonSpellFireball(World world, OwnerIdentity owner, double x, double y, double z, Vec3 direction,
        double acceleration, DragonBreathStats stats) {
        super(world, owner, x, y, z);
        setSize(1, 1);
        this.stats = stats;
        accelerationX = direction.xCoord * acceleration;
        accelerationY = direction.yCoord * acceleration;
        accelerationZ = direction.zCoord * acceleration;
        expiresAt = world.getTotalWorldTime() + LIFETIME;
    }

    @Override
    protected float getGravityVelocity() {
        return 0;
    }

    @Override
    public boolean canRenderOnFire() {
        return false;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (isDead) return;
        if (!worldObj.isRemote && (expiresAt <= 0 || worldObj.getTotalWorldTime() >= expiresAt)) {
            setDead();
            return;
        }
        // Its own drag in place of the throwable's
        boolean water = isInWater();
        double thrownDrag = ProjectileFlight.THROWN.drag(water);
        motionX = nextVelocity(motionX / thrownDrag, accelerationX, water);
        motionY = nextVelocity(motionY / thrownDrag, accelerationY, water);
        motionZ = nextVelocity(motionZ / thrownDrag, accelerationZ, water);
        if (worldObj.isRemote) UralteZauber.proxy.dragonFireballTrail(this);
    }

    public static double nextVelocity(double current, double acceleration, boolean water) {
        return (current + acceleration) * ProjectileFlight.DRAGON_FIREBALL.drag(water);
    }

    @Override
    protected void onImpact(MovingObjectPosition impact) {
        if (worldObj.isRemote || impact.entityHit != null && !SpellDamage.canAffect(this, impact.entityHit)) return;
        double x = posX, y = posY, z = posZ, best = 16;
        for (Object object : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(4, 2, 4))) {
            var living = (EntityLivingBase) object;
            double distance = getDistanceSqToEntity(living);
            if (living.isEntityAlive() && distance < best && SpellDamage.canAffect(this, living)) {
                best = distance;
                x = living.posX;
                y = living.boundingBox.minY;
                z = living.posZ;
            }
        }
        var cloud = new EntityDragonBreathCloud(worldObj);
        cloud.configure(stats);
        cloud.initialize(
            OwnerIdentity.of(getSpellOwnerId(), getSpellOwnerEntity()),
            x,
            y,
            z,
            stats.duration() + stats.waitTicks(),
            stats.radius(),
            stats.damage(),
            stats.undeadHealing());
        worldObj.spawnEntityInWorld(cloud);
        playSound("uraltezauber:entity.dragon_fireball.hit", 1, 1);
        worldObj.setEntityState(this, (byte) 18);
        setDead();
    }

    @Override
    public void handleHealthUpdate(byte state) {
        if (state == 18) for (int i = 0; i < 12; i++) UralteZauber.proxy.dragonFireballTrail(this);
        else super.handleHealthUpdate(state);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        stats.write(nbt);
        nbt.setLong("expiresAt", expiresAt);
        nbt.setDouble("accelX", accelerationX);
        nbt.setDouble("accelY", accelerationY);
        nbt.setDouble("accelZ", accelerationZ);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        stats = DragonBreathStats.read(nbt);
        expiresAt = nbt.getLong("expiresAt");
        accelerationX = checked(nbt.getDouble("accelX"));
        accelerationY = checked(nbt.getDouble("accelY"));
        accelerationZ = checked(nbt.getDouble("accelZ"));
    }

    @Override
    public void writeSpawnData(ByteBuf data) {
        super.writeSpawnData(data);
        data.writeLong(expiresAt);
        data.writeDouble(accelerationX);
        data.writeDouble(accelerationY);
        data.writeDouble(accelerationZ);
    }

    @Override
    public void readSpawnData(ByteBuf data) {
        super.readSpawnData(data);
        expiresAt = data.readLong();
        accelerationX = checked(data.readDouble());
        accelerationY = checked(data.readDouble());
        accelerationZ = checked(data.readDouble());
    }

    private static double checked(double acceleration) {
        if (!Double.isFinite(acceleration) || Math.abs(acceleration) > 1)
            throw new IllegalArgumentException("Invalid dragon acceleration");
        return acceleration;
    }
}
