package industries.angelic.uraltezauber.common.entity;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.damage.SpellDamageType;
import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.effect.ModPotions;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.protection.SpellBlockPlacement;
import industries.angelic.uraltezauber.common.spell.IceChargeStats;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import io.netty.buffer.ByteBuf;

/** Thrown Ice Charge with Frost splash, terrain freezing, and radial Ice Shards. */
public final class EntityIceCharge extends EntityBomb {

    private static final String DAMAGE_KEY = "damage";
    private static final String EFFECT_RADIUS_KEY = "effectRadius";
    private static final String DIRECT_DURATION_KEY = "directEffectDuration";
    private static final String DIRECT_STRENGTH_KEY = "directEffectStrength";
    private static final String SPLASH_DURATION_KEY = "splashEffectDuration";
    private static final String SPLASH_STRENGTH_KEY = "splashEffectStrength";
    private static final String ICE_SHARDS_KEY = "iceShards";
    private static final String SHARD_DAMAGE_KEY = "shardDamage";
    private static final String SHARD_DURATION_KEY = "shardEffectDuration";
    private static final String SHARD_STRENGTH_KEY = "shardEffectStrength";
    private static final String SMASH_SOUND = UralteZauber.MODID + ":entity.ice_charge.smash";
    private static final String ICE_SOUND = UralteZauber.MODID + ":entity.ice_charge.ice";
    private static final int SURFACE_RANGE = 7;
    private static final double SHARD_VELOCITY = 1.5;

    private float damage;
    private double effectRadius;
    private int directEffectDuration;
    private int directEffectStrength;
    private int splashEffectDuration;
    private int splashEffectStrength;
    private int iceShards;
    private float shardDamage;
    private int shardEffectDuration;
    private int shardEffectStrength;

    public EntityIceCharge(World world) {
        super(world);
    }

    public EntityIceCharge(World world, EntityLivingBase caster, IceChargeStats stats) {
        super(world, caster, stats.getRange(), (float) stats.getBlastMultiplier());
        setStats(stats);
    }

    EntityIceCharge(World world, EntityLivingBase caster, double range, float damage, double effectRadius,
        int directEffectDuration, int directEffectStrength, int splashEffectDuration, int splashEffectStrength,
        int iceShards, float shardDamage, int shardEffectDuration, int shardEffectStrength, float blastMultiplier) {
        super(world, caster, range, blastMultiplier);
        setResolvedStats(
            damage,
            effectRadius,
            directEffectDuration,
            directEffectStrength,
            splashEffectDuration,
            splashEffectStrength,
            iceShards,
            shardDamage,
            shardEffectDuration,
            shardEffectStrength);
    }

    public EntityIceCharge(World world, OwnerIdentity owner, double x, double y, double z, Vec3 direction,
        IceChargeStats stats) {
        super(world, owner, x, y, z, direction, stats.getRange(), (float) stats.getBlastMultiplier());
        setStats(stats);
    }

    @Override
    protected void onImpact(MovingObjectPosition impact) {
        if (!worldObj.isRemote) {
            Entity directTarget = impact.entityHit;
            applyDirectHit(directTarget);
            applySplash(directTarget);
            freezeNearbyTerrain();
            releaseIceShards();
            UralteZauberNetwork.sendBombEffect(
                SpellIds.ICE_CHARGE,
                this,
                visualScale(
                    SpellIds.ICE_CHARGE,
                    industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties.EFFECT_RADIUS,
                    effectRadius));
            playSound(SMASH_SOUND, 1.5F, rand.nextFloat() * 0.4F + 0.6F);
            playSound(ICE_SOUND, 1.2F, rand.nextFloat() * 0.4F + 1.2F);
        }
        setDead();
    }

    private void applyDirectHit(Entity target) {
        if (target == null || !SpellDamage.canAffect(this, target)) {
            return;
        }
        SpellDamage.attackIndirectProjectile(SpellIds.ICE_CHARGE, this, this, target, damage, SpellDamageType.FROST);
        if (target instanceof EntityLivingBase living && !SpellDamage.isImmune(SpellDamageType.FROST, living)) {
            living.addPotionEffect(new PotionEffect(ModPotions.frost.id, directEffectDuration, directEffectStrength));
        }
    }

    @SuppressWarnings("unchecked")
    private void applySplash(Entity directTarget) {
        if (effectRadius <= 0) {
            return;
        }
        AxisAlignedBB area = AxisAlignedBB.getBoundingBox(
            posX - effectRadius,
            posY - effectRadius,
            posZ - effectRadius,
            posX + effectRadius,
            posY + effectRadius,
            posZ + effectRadius);
        List<EntityLivingBase> targets = worldObj.getEntitiesWithinAABB(EntityLivingBase.class, area);
        double radiusSquared = effectRadius * effectRadius;
        for (EntityLivingBase target : targets) {
            if (target == directTarget || getSpellOwnerId().equals(target.getUniqueID())
                || target.getDistanceSq(posX, posY, posZ) > radiusSquared
                || SpellDamage.isImmune(SpellDamageType.FROST, target)
                || !SpellDamage.canAffect(this, target)) {
                continue;
            }
            target.addPotionEffect(new PotionEffect(ModPotions.frost.id, splashEffectDuration, splashEffectStrength));
        }
    }

    private void freezeNearbyTerrain() {
        int originY = MathHelper.floor_double(posY);
        for (int offsetX = -1; offsetX <= 1; offsetX++) {
            for (int offsetZ = -1; offsetZ <= 1; offsetZ++) {
                int x = MathHelper.floor_double(posX + offsetX);
                int z = MathHelper.floor_double(posZ + offsetZ);
                Integer surfaceY = nearestSurface(worldObj, x, originY, z, SURFACE_RANGE);
                if (surfaceY == null) {
                    continue;
                }
                double distance = Math.sqrt(getDistanceSq(x, surfaceY, z));
                boolean selected = rand.nextInt((int) distance * 2 + 1) < 1;
                if (!selected || distance >= 2) {
                    continue;
                }
                int belowY = surfaceY - 1;
                if (worldObj.getBlock(x, belowY, z) == Blocks.water) {
                    SpellBlockPlacement
                        .place(getThrower(), getOwnerIdentity(), worldObj, x, belowY, z, 1, Blocks.ice, 0);
                } else if (worldObj.isAirBlock(x, surfaceY, z)
                    && Blocks.snow_layer.canPlaceBlockAt(worldObj, x, surfaceY, z)) {
                        SpellBlockPlacement
                            .place(getThrower(), getOwnerIdentity(), worldObj, x, surfaceY, z, 1, Blocks.snow_layer, 0);
                    }
            }
        }
    }

    static Integer nearestSurface(World world, int x, int originY, int z, int range) {
        Integer surface = null;
        int currentBest = Integer.MAX_VALUE;
        for (int offset = -range; offset <= range && offset < currentBest; offset++) {
            int y = originY + offset;
            if (!world.blockExists(x, y, z) || !world.blockExists(x, y + 1, z)) {
                continue;
            }
            boolean solidOrLiquid = world.getBlock(x, y, z)
                .getMaterial()
                .isLiquid() || world.isSideSolid(x, y, z, ForgeDirection.UP);
            if (solidOrLiquid && world.isAirBlock(x, y + 1, z)) {
                surface = y + 1;
                currentBest = Math.abs(offset);
            }
        }
        return surface;
    }

    private void releaseIceShards() {
        OwnerIdentity owner = getOwnerIdentity();
        for (int index = 0; index < iceShards; index++) {
            double deltaX = rand.nextDouble() - 0.5;
            double deltaY = rand.nextDouble() - 0.5;
            double deltaZ = rand.nextDouble() - 0.5;
            EntityIceShard shard = new EntityIceShard(
                worldObj,
                owner,
                shardDamage,
                shardEffectDuration,
                shardEffectStrength);
            shard.setPosition(posX + deltaX, posY + deltaY, posZ + deltaZ);
            shard.setVelocity(deltaX * SHARD_VELOCITY, deltaY * SHARD_VELOCITY, deltaZ * SHARD_VELOCITY);
            worldObj.spawnEntityInWorld(shard);
        }
    }

    @Override
    public boolean canRenderOnFire() {
        return false;
    }

    private void setStats(IceChargeStats stats) {
        setResolvedStats(
            (float) stats.getDamage(),
            stats.getEffectRadius(),
            stats.getDirectEffectDuration(),
            stats.getDirectEffectStrength(),
            stats.getSplashEffectDuration(),
            stats.getSplashEffectStrength(),
            stats.getIceShards(),
            (float) stats.getShardDamage(),
            stats.getShardEffectDuration(),
            stats.getShardEffectStrength());
    }

    private void setResolvedStats(float resolvedDamage, double resolvedRadius, int directDuration, int directStrength,
        int splashDuration, int splashStrength, int resolvedIceShards, float resolvedShardDamage,
        int resolvedShardDuration, int resolvedShardStrength) {
        damage = requireFloat(resolvedDamage, DAMAGE_KEY);
        effectRadius = requireDouble(resolvedRadius, EFFECT_RADIUS_KEY);
        directEffectDuration = requireInteger(directDuration, DIRECT_DURATION_KEY);
        directEffectStrength = requireInteger(directStrength, DIRECT_STRENGTH_KEY);
        splashEffectDuration = requireInteger(splashDuration, SPLASH_DURATION_KEY);
        splashEffectStrength = requireInteger(splashStrength, SPLASH_STRENGTH_KEY);
        iceShards = requireInteger(resolvedIceShards, ICE_SHARDS_KEY);
        shardDamage = requireFloat(resolvedShardDamage, SHARD_DAMAGE_KEY);
        shardEffectDuration = requireInteger(resolvedShardDuration, SHARD_DURATION_KEY);
        shardEffectStrength = requireInteger(resolvedShardStrength, SHARD_STRENGTH_KEY);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setFloat(DAMAGE_KEY, damage);
        compound.setDouble(EFFECT_RADIUS_KEY, effectRadius);
        compound.setInteger(DIRECT_DURATION_KEY, directEffectDuration);
        compound.setInteger(DIRECT_STRENGTH_KEY, directEffectStrength);
        compound.setInteger(SPLASH_DURATION_KEY, splashEffectDuration);
        compound.setInteger(SPLASH_STRENGTH_KEY, splashEffectStrength);
        compound.setInteger(ICE_SHARDS_KEY, iceShards);
        compound.setFloat(SHARD_DAMAGE_KEY, shardDamage);
        compound.setInteger(SHARD_DURATION_KEY, shardEffectDuration);
        compound.setInteger(SHARD_STRENGTH_KEY, shardEffectStrength);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        setResolvedStats(
            compound.getFloat(DAMAGE_KEY),
            compound.getDouble(EFFECT_RADIUS_KEY),
            compound.getInteger(DIRECT_DURATION_KEY),
            compound.getInteger(DIRECT_STRENGTH_KEY),
            compound.getInteger(SPLASH_DURATION_KEY),
            compound.getInteger(SPLASH_STRENGTH_KEY),
            compound.getInteger(ICE_SHARDS_KEY),
            compound.getFloat(SHARD_DAMAGE_KEY),
            compound.getInteger(SHARD_DURATION_KEY),
            compound.getInteger(SHARD_STRENGTH_KEY));
    }

    @Override
    protected void writeBombSpawnData(ByteBuf buffer) {
        buffer.writeFloat(damage);
        buffer.writeDouble(effectRadius);
        buffer.writeInt(directEffectDuration);
        buffer.writeInt(directEffectStrength);
        buffer.writeInt(splashEffectDuration);
        buffer.writeInt(splashEffectStrength);
        buffer.writeInt(iceShards);
        buffer.writeFloat(shardDamage);
        buffer.writeInt(shardEffectDuration);
        buffer.writeInt(shardEffectStrength);
    }

    @Override
    protected void readBombSpawnData(ByteBuf buffer) {
        setResolvedStats(
            buffer.readFloat(),
            buffer.readDouble(),
            buffer.readInt(),
            buffer.readInt(),
            buffer.readInt(),
            buffer.readInt(),
            buffer.readInt(),
            buffer.readFloat(),
            buffer.readInt(),
            buffer.readInt());
    }

    public float getDamage() {
        return damage;
    }

    public double getEffectRadius() {
        return effectRadius;
    }

    public int getDirectEffectDuration() {
        return directEffectDuration;
    }

    public int getDirectEffectStrength() {
        return directEffectStrength;
    }

    public int getSplashEffectDuration() {
        return splashEffectDuration;
    }

    public int getSplashEffectStrength() {
        return splashEffectStrength;
    }

    public int getIceShards() {
        return iceShards;
    }

    public float getShardDamage() {
        return shardDamage;
    }

    public int getShardEffectDuration() {
        return shardEffectDuration;
    }

    public int getShardEffectStrength() {
        return shardEffectStrength;
    }

    private static float requireFloat(float value, String name) {
        if (!Float.isFinite(value) || value < 0) {
            throw new IllegalArgumentException(name + " must be a non-negative finite float");
        }
        return value;
    }

    private static double requireDouble(double value, String name) {
        if (!Double.isFinite(value) || value < 0) {
            throw new IllegalArgumentException(name + " must be a non-negative finite number");
        }
        return value;
    }

    private static int requireInteger(int value, String name) {
        if (value < 0) {
            throw new IllegalArgumentException(name + " must be non-negative");
        }
        return value;
    }
}
