package industries.angelic.uraltezauber.common.entity;

import java.util.Objects;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityWitherSkull;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.Explosion;
import net.minecraft.world.World;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import industries.angelic.uraltezauber.api.damage.SpellDamageType;
import industries.angelic.uraltezauber.api.ownership.ISpellOwned;
import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.protection.SpellBlockDamage;
import industries.angelic.uraltezauber.common.protection.SpellProtections;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import io.netty.buffer.ByteBuf;

/** Vanilla wither-skull flight and rendering with persistent spell ownership. */
public final class EntitySpellWitherSkull extends EntityWitherSkull implements ISpellOwned, IEntityAdditionalSpawnData {

    private static final UUID NO_ENTITY = new UUID(0, 0);
    private static final String OWNER_MOST_KEY = "uralteZauberOwnerMost";
    private static final String OWNER_LEAST_KEY = "uralteZauberOwnerLeast";
    private static final String SHOOTER_MOST_KEY = "uralteZauberShooterMost";
    private static final String SHOOTER_LEAST_KEY = "uralteZauberShooterLeast";
    private static final String ACCELERATION_X_KEY = "uralteZauberAccelerationX";
    private static final String ACCELERATION_Y_KEY = "uralteZauberAccelerationY";
    private static final String ACCELERATION_Z_KEY = "uralteZauberAccelerationZ";
    private static final float SHOOTER_DAMAGE = 8;
    private static final float CASTERLESS_DAMAGE = 5;
    private static final float EXPLOSION_POWER = 1;

    private UUID ownerId = NO_ENTITY;
    private Entity ownerEntity;
    private UUID shooterId = NO_ENTITY;

    public EntitySpellWitherSkull(World world) {
        super(world);
    }

    public EntitySpellWitherSkull(World world, OwnerIdentity owner, EntityLivingBase shooter, double x, double y,
        double z, double directionX, double directionY, double directionZ, double acceleration) {
        super(world);
        setOwner(owner);
        setShooter(shooter);
        setPosition(x, y, z);
        setAcceleration(directionX, directionY, directionZ, acceleration);
        alignRotationWithAcceleration();
    }

    @Override
    public void onUpdate() {
        if (shootingEntity == null) {
            shootingEntity = resolveLiving(shooterId);
        }
        super.onUpdate();

        if (!isDead) {
            // EntityFireball derives its first rotation from its still-zero motion before applying
            // acceleration, then eases back toward the actual trajectory for several ticks.
            // This projectile's motion remains collinear with its constant acceleration, so keep
            // the model aligned with that trajectory without changing vanilla flight physics.
            alignRotationWithAcceleration();
        }
    }

    /** Slowed each tick as the flight its marker follows. */
    @Override
    protected float getMotionFactor() {
        return isInvulnerable() ? super.getMotionFactor() : (float) ProjectileFlight.FIREBALL.drag;
    }

    @Override
    protected void onImpact(MovingObjectPosition impact) {
        if (worldObj.isRemote) {
            return;
        }

        if (impact.entityHit != null && SpellDamage.canAffect(getOwnerIdentity(), impact.entityHit)) {
            EntityLivingBase shooter = getShooterEntity();
            boolean damaged = SpellDamage.attackIndirectProjectile(
                SpellIds.WITHER_SKULL,
                this,
                this,
                impact.entityHit,
                shooter == null ? CASTERLESS_DAMAGE : SHOOTER_DAMAGE,
                SpellDamageType.MAGIC);
            if (damaged && !impact.entityHit.isEntityAlive() && shooter != null) {
                shooter.heal(5);
            }
            if (impact.entityHit instanceof EntityLivingBase living) {
                int duration = witherDurationTicks(worldObj.difficultySetting);
                if (duration > 0) {
                    living.addPotionEffect(new PotionEffect(Potion.wither.id, duration, 1));
                }
            }
        }

        boolean terrainDamage = SpellBlockDamage.isAllowed(getOwnerIdentity(), worldObj);
        worldObj.newExplosion(this, posX, posY, posZ, EXPLOSION_POWER, false, terrainDamage);
        setDead();
    }

    @Override
    public boolean func_145774_a(Explosion explosion, World world, int x, int y, int z, Block block,
        float remainingPower) {
        return SpellProtections.canEditBlock(getOwnerIdentity(), world, x, y, z)
            && super.func_145774_a(explosion, world, x, y, z, block, remainingPower);
    }

    @Override
    public UUID getSpellOwnerId() {
        return ownerId;
    }

    @Override
    public Entity getSpellOwnerEntity() {
        if (ownerEntity != null && !ownerEntity.isDead && ownerId.equals(ownerEntity.getUniqueID())) {
            return ownerEntity;
        }
        ownerEntity = resolveEntity(ownerId);
        return ownerEntity;
    }

    public OwnerIdentity getOwnerIdentity() {
        Entity loadedOwner = getSpellOwnerEntity();
        return loadedOwner == null ? OwnerIdentity.of(ownerId) : OwnerIdentity.of(ownerId, loadedOwner);
    }

    public EntityLivingBase getShooterEntity() {
        if (shootingEntity != null && !shootingEntity.isDead && shooterId.equals(shootingEntity.getUniqueID())) {
            return shootingEntity;
        }
        shootingEntity = resolveLiving(shooterId);
        return shootingEntity;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setLong(OWNER_MOST_KEY, ownerId.getMostSignificantBits());
        compound.setLong(OWNER_LEAST_KEY, ownerId.getLeastSignificantBits());
        compound.setLong(SHOOTER_MOST_KEY, shooterId.getMostSignificantBits());
        compound.setLong(SHOOTER_LEAST_KEY, shooterId.getLeastSignificantBits());
        compound.setDouble(ACCELERATION_X_KEY, accelerationX);
        compound.setDouble(ACCELERATION_Y_KEY, accelerationY);
        compound.setDouble(ACCELERATION_Z_KEY, accelerationZ);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        ownerId = readUuid(compound, OWNER_MOST_KEY, OWNER_LEAST_KEY);
        shooterId = readUuid(compound, SHOOTER_MOST_KEY, SHOOTER_LEAST_KEY);
        ownerEntity = null;
        shootingEntity = null;
        accelerationX = requireFinite(compound.getDouble(ACCELERATION_X_KEY), ACCELERATION_X_KEY);
        accelerationY = requireFinite(compound.getDouble(ACCELERATION_Y_KEY), ACCELERATION_Y_KEY);
        accelerationZ = requireFinite(compound.getDouble(ACCELERATION_Z_KEY), ACCELERATION_Z_KEY);
        alignRotationWithAcceleration();
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        writeUuid(buffer, ownerId);
        writeUuid(buffer, shooterId);
        buffer.writeDouble(accelerationX);
        buffer.writeDouble(accelerationY);
        buffer.writeDouble(accelerationZ);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        ownerId = readUuid(buffer);
        shooterId = readUuid(buffer);
        ownerEntity = null;
        shootingEntity = null;
        accelerationX = requireFinite(buffer.readDouble(), ACCELERATION_X_KEY);
        accelerationY = requireFinite(buffer.readDouble(), ACCELERATION_Y_KEY);
        accelerationZ = requireFinite(buffer.readDouble(), ACCELERATION_Z_KEY);
        alignRotationWithAcceleration();
    }

    static int witherDurationTicks(EnumDifficulty difficulty) {
        return difficulty == EnumDifficulty.NORMAL ? 200 : difficulty == EnumDifficulty.HARD ? 800 : 0;
    }

    private void setOwner(OwnerIdentity owner) {
        Objects.requireNonNull(owner, "owner");
        ownerId = owner.getId();
        ownerEntity = owner.getEntity();
    }

    private void setShooter(EntityLivingBase shooter) {
        shootingEntity = shooter;
        shooterId = shooter == null ? NO_ENTITY : shooter.getUniqueID();
    }

    private void setAcceleration(double x, double y, double z, double acceleration) {
        double length = Math.sqrt(x * x + y * y + z * z);
        if (!Double.isFinite(length) || length <= 0 || !Double.isFinite(acceleration) || acceleration <= 0) {
            throw new IllegalArgumentException("Wither skull direction and acceleration must be positive and finite");
        }
        accelerationX = requireFinite(x / length * acceleration, ACCELERATION_X_KEY);
        accelerationY = requireFinite(y / length * acceleration, ACCELERATION_Y_KEY);
        accelerationZ = requireFinite(z / length * acceleration, ACCELERATION_Z_KEY);
    }

    void alignRotationWithAcceleration() {
        double horizontal = Math.sqrt(accelerationX * accelerationX + accelerationZ * accelerationZ);
        rotationYaw = (float) (Math.atan2(accelerationZ, accelerationX) * 180 / Math.PI) + 90;
        rotationPitch = (float) (Math.atan2(horizontal, accelerationY) * 180 / Math.PI) - 90;
        prevRotationYaw = rotationYaw;
        prevRotationPitch = rotationPitch;
    }

    private EntityLivingBase resolveLiving(UUID id) {
        Entity entity = resolveEntity(id);
        return entity instanceof EntityLivingBase ? (EntityLivingBase) entity : null;
    }

    private Entity resolveEntity(UUID id) {
        if (worldObj == null || NO_ENTITY.equals(id)) {
            return null;
        }
        Entity player = worldObj.func_152378_a(id);
        if (player != null && !player.isDead) {
            return player;
        }
        for (Object loaded : worldObj.loadedEntityList) {
            if (loaded instanceof Entity entity && !entity.isDead && id.equals(entity.getUniqueID())) {
                return entity;
            }
        }
        return null;
    }

    private static UUID readUuid(NBTTagCompound compound, String mostKey, String leastKey) {
        return new UUID(compound.getLong(mostKey), compound.getLong(leastKey));
    }

    private static void writeUuid(ByteBuf buffer, UUID id) {
        buffer.writeLong(id.getMostSignificantBits());
        buffer.writeLong(id.getLeastSignificantBits());
    }

    private static UUID readUuid(ByteBuf buffer) {
        return new UUID(buffer.readLong(), buffer.readLong());
    }

    private static double requireFinite(double value, String name) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be finite");
        }
        return value;
    }
}
