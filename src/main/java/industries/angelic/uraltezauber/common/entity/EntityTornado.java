package industries.angelic.uraltezauber.common.entity;

import java.util.List;

import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.damage.SpellDamageType;
import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.protection.SpellMovement;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.common.spell.TornadoStats;
import io.netty.buffer.ByteBuf;

/** Moving terrain-particle construct which pulls nearby targets skywards. */
public final class EntityTornado extends EntityMagicConstruct {

    public static final float HEIGHT = 8;

    private static final String EFFECT_RADIUS_KEY = "effectRadius";
    private static final String DAMAGE_KEY = "damage";
    private static final String UPWARD_ACCELERATION_KEY = "upwardAcceleration";
    private static final String VELOCITY_X_KEY = "velocityX";
    private static final String VELOCITY_Z_KEY = "velocityZ";
    private static final int SURFACE_SEARCH_OFFSET = 3;
    private static final int SURFACE_SEARCH_RANGE = 5;
    private static final int FIRE_TORNADO_SECONDS = 5;
    private static final int TARGET_FIRE_SECONDS = 4;

    private double effectRadius = 4;
    private float damage = 1;
    private double upwardAcceleration = 0.2;
    private double horizontalVelocityX;
    private double horizontalVelocityZ;

    public EntityTornado(World world) {
        super(world);
        updateSize();
    }

    public EntityTornado(World world, OwnerIdentity owner, double x, double y, double z, TornadoStats stats,
        double horizontalVelocityX, double horizontalVelocityZ) {
        this(world);
        initializeConstruct(owner, stats.getDuration());
        effectRadius = requirePositiveFinite(stats.getEffectRadius(), EFFECT_RADIUS_KEY);
        damage = requireNonNegativeFiniteFloat(stats.getDamage(), DAMAGE_KEY);
        upwardAcceleration = requireNonNegativeFinite(stats.getUpwardAcceleration(), UPWARD_ACCELERATION_KEY);
        this.horizontalVelocityX = requireFinite(horizontalVelocityX, VELOCITY_X_KEY);
        this.horizontalVelocityZ = requireFinite(horizontalVelocityZ, VELOCITY_Z_KEY);
        updateSize();
        setPosition(x, y, z);
    }

    EntityTornado(World world, OwnerIdentity owner, int lifetime, double effectRadius, float damage,
        double upwardAcceleration, double horizontalVelocityX, double horizontalVelocityZ) {
        this(world);
        initializeConstruct(owner, lifetime);
        this.effectRadius = requirePositiveFinite(effectRadius, EFFECT_RADIUS_KEY);
        this.damage = requireNonNegativeFiniteFloat(damage, DAMAGE_KEY);
        this.upwardAcceleration = requireNonNegativeFinite(upwardAcceleration, UPWARD_ACCELERATION_KEY);
        this.horizontalVelocityX = requireFinite(horizontalVelocityX, VELOCITY_X_KEY);
        this.horizontalVelocityZ = requireFinite(horizontalVelocityZ, VELOCITY_Z_KEY);
        updateSize();
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (isDead) {
            return;
        }

        moveEntity(horizontalVelocityX, motionY, horizontalVelocityZ);
        igniteAboveLava();
        if (worldObj.isRemote) {
            UralteZauber.proxy.spawnTornadoParticles(this);
        } else {
            affectTargets();
        }
    }

    private void igniteAboveLava() {
        int x = MathHelper.floor_double(posX);
        int z = MathHelper.floor_double(posZ);
        Integer surface = nearestSurfaceY(
            worldObj,
            x,
            MathHelper.floor_double(posY) + SURFACE_SEARCH_OFFSET,
            z,
            SURFACE_SEARCH_RANGE);
        if (surface != null && worldObj.getBlock(x, surface - 1, z)
            .getMaterial() == Material.lava) {
            setFire(FIRE_TORNADO_SECONDS);
        }
    }

    @SuppressWarnings("unchecked")
    private void affectTargets() {
        double radius = getPullRadius();
        AxisAlignedBB area = AxisAlignedBB
            .getBoundingBox(posX - radius, posY - radius, posZ - radius, posX + radius, posY + radius, posZ + radius);
        List<EntityLivingBase> targets = worldObj.getEntitiesWithinAABB(EntityLivingBase.class, area);
        OwnerIdentity owner = getOwnerIdentity();
        for (EntityLivingBase target : targets) {
            if (isWithinRadius(target, posX, posY, posZ, radius)) {
                affectTarget(owner, target);
            }
        }
    }

    boolean affectTarget(OwnerIdentity owner, EntityLivingBase target) {
        if (!target.isEntityAlive() || getSpellOwnerId().equals(target.getUniqueID())
            || !SpellDamage.canAffect(owner, target)
            || !SpellMovement.canMove(owner, target)) {
            return false;
        }

        double deltaX = posX - target.posX;
        double deltaZ = posZ - target.posZ;
        double velocityX = (deltaX > 0 ? 0.5 : -0.5) - deltaX * 0.125;
        double velocityZ = (deltaZ > 0 ? 0.5 : -0.5) - deltaZ * 0.125;
        double velocityY = target.motionY + upwardAcceleration;
        if (isBurning()) {
            target.setFire(TARGET_FIRE_SECONDS);
        }
        SpellDamage
            .attackIndirectWithoutKnockback(SpellIds.TORNADO, this, owner, target, damage, SpellDamageType.MAGIC);
        target.motionX = velocityX;
        target.motionY = velocityY;
        target.motionZ = velocityZ;
        target.velocityChanged = true;
        if (target instanceof EntityPlayerMP player) {
            player.playerNetServerHandler.sendPacket(new S12PacketEntityVelocity(player));
        }
        return true;
    }

    static boolean isWithinRadius(EntityLivingBase target, double x, double y, double z, double radius) {
        double deltaX = target.posX - x;
        double deltaY = target.posY - y;
        double deltaZ = target.posZ - z;
        return deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ <= radius * radius;
    }

    /** Ports Wizardry's lower-first, double-sided non-air-to-air surface scan. */
    public static Integer nearestSurfaceY(World world, int x, int originY, int z, int range) {
        Integer surface = null;
        int currentBest = Integer.MAX_VALUE;
        for (int offset = -range; offset <= range && offset < currentBest; offset++) {
            int y = originY + offset;
            if (!world.isAirBlock(x, y, z) && world.isAirBlock(x, y + 1, z)) {
                surface = y + 1;
                currentBest = Math.abs(offset);
            }
        }
        return surface;
    }

    @Override
    protected void writeConstructToNBT(NBTTagCompound compound) {
        compound.setDouble(EFFECT_RADIUS_KEY, effectRadius);
        compound.setFloat(DAMAGE_KEY, damage);
        compound.setDouble(UPWARD_ACCELERATION_KEY, upwardAcceleration);
        compound.setDouble(VELOCITY_X_KEY, horizontalVelocityX);
        compound.setDouble(VELOCITY_Z_KEY, horizontalVelocityZ);
    }

    @Override
    protected void readConstructFromNBT(NBTTagCompound compound) {
        effectRadius = requirePositiveFinite(compound.getDouble(EFFECT_RADIUS_KEY), EFFECT_RADIUS_KEY);
        damage = requireNonNegativeFiniteFloat(compound.getFloat(DAMAGE_KEY), DAMAGE_KEY);
        upwardAcceleration = requireNonNegativeFinite(
            compound.getDouble(UPWARD_ACCELERATION_KEY),
            UPWARD_ACCELERATION_KEY);
        horizontalVelocityX = requireFinite(compound.getDouble(VELOCITY_X_KEY), VELOCITY_X_KEY);
        horizontalVelocityZ = requireFinite(compound.getDouble(VELOCITY_Z_KEY), VELOCITY_Z_KEY);
        updateSize();
    }

    @Override
    protected void writeConstructSpawnData(ByteBuf buffer) {
        buffer.writeDouble(effectRadius);
        buffer.writeFloat(damage);
        buffer.writeDouble(upwardAcceleration);
        buffer.writeDouble(horizontalVelocityX);
        buffer.writeDouble(horizontalVelocityZ);
    }

    @Override
    protected void readConstructSpawnData(ByteBuf buffer) {
        effectRadius = requirePositiveFinite(buffer.readDouble(), EFFECT_RADIUS_KEY);
        damage = requireNonNegativeFiniteFloat(buffer.readFloat(), DAMAGE_KEY);
        upwardAcceleration = requireNonNegativeFinite(buffer.readDouble(), UPWARD_ACCELERATION_KEY);
        horizontalVelocityX = requireFinite(buffer.readDouble(), VELOCITY_X_KEY);
        horizontalVelocityZ = requireFinite(buffer.readDouble(), VELOCITY_Z_KEY);
        updateSize();
    }

    /** Horizontal reach at ground level, shared by targeting and the dust drawn into the funnel. */
    public double getPullRadius() {
        return effectRadius / 2;
    }

    public double getEffectRadius() {
        return effectRadius;
    }

    public float getDamage() {
        return damage;
    }

    public double getUpwardAcceleration() {
        return upwardAcceleration;
    }

    public double getHorizontalVelocityX() {
        return horizontalVelocityX;
    }

    public double getHorizontalVelocityZ() {
        return horizontalVelocityZ;
    }

    private void updateSize() {
        setSize((float) effectRadius, HEIGHT);
    }

    private static double requirePositiveFinite(double value, String name) {
        if (value <= 0 || !Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be a positive finite number");
        }
        return value;
    }

    private static double requireNonNegativeFinite(double value, String name) {
        if (value < 0 || !Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be a non-negative finite number");
        }
        return value;
    }

    private static float requireNonNegativeFiniteFloat(double value, String name) {
        if (value < 0 || value > Float.MAX_VALUE || !Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be a non-negative finite float");
        }
        return (float) value;
    }

    private static double requireFinite(double value, String name) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be finite");
        }
        return value;
    }
}
