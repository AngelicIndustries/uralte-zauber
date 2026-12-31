package industries.angelic.uraltezauber.common.entity;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.api.damage.SpellDamageType;
import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.SparkBombStats;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import io.netty.buffer.ByteBuf;

/** Official Spark Bomb direct shock and bounded secondary-chain behavior. */
public final class EntitySparkBomb extends EntityBomb {

    private static final String DIRECT_DAMAGE_KEY = "directDamage";
    private static final String EFFECT_RADIUS_KEY = "effectRadius";
    private static final String SECONDARY_MAX_TARGETS_KEY = "secondaryMaxTargets";
    private static final String SPLASH_DAMAGE_KEY = "splashDamage";
    private static final String DIRECT_HIT_SOUND = "damage.hit";
    private static final String IMPACT_SOUND = "fireworks.blast_far";
    private static final String CHAIN_SOUND = "uraltezauber:entity.spark_bomb.chain";

    private float directDamage;
    private double effectRadius;
    private int secondaryMaxTargets;
    private float splashDamage;

    public EntitySparkBomb(World world) {
        super(world);
    }

    public EntitySparkBomb(World world, EntityLivingBase caster, SparkBombStats stats) {
        super(world, caster, stats.getRange(), (float) stats.getBlastMultiplier());
        setStats(stats);
    }

    EntitySparkBomb(World world, EntityLivingBase caster, double range, float directDamage, double effectRadius,
        int secondaryMaxTargets, float splashDamage, float blastMultiplier) {
        super(world, caster, range, blastMultiplier);
        this.directDamage = requireFloat(directDamage, DIRECT_DAMAGE_KEY);
        this.effectRadius = requireDouble(effectRadius, EFFECT_RADIUS_KEY);
        this.secondaryMaxTargets = requireInteger(secondaryMaxTargets, SECONDARY_MAX_TARGETS_KEY);
        this.splashDamage = requireFloat(splashDamage, SPLASH_DAMAGE_KEY);
    }

    public EntitySparkBomb(World world, OwnerIdentity owner, double x, double y, double z, Vec3 direction,
        SparkBombStats stats) {
        super(world, owner, x, y, z, direction, stats.getRange(), (float) stats.getBlastMultiplier());
        setStats(stats);
    }

    public EntitySparkBomb(World world, OwnerIdentity owner, double x, double y, double z, SparkBombStats stats) {
        super(world, owner, x, y, z, (float) stats.getBlastMultiplier());
        setStats(stats);
    }

    @Override
    protected void onImpact(MovingObjectPosition impact) {
        if (!worldObj.isRemote) {
            Entity directTarget = impact.entityHit;
            if (directTarget != null) {
                applyDirectHit(directTarget);
                playSound(DIRECT_HIT_SOUND, 1, 1.2F / (rand.nextFloat() * 0.2F + 0.9F));
            }
            List<Integer> secondaryTargetIds = applySecondaryHits(directTarget);
            UralteZauberNetwork.sendBombEffect(
                SpellIds.SPARK_BOMB,
                this,
                visualScale(
                    SpellIds.SPARK_BOMB,
                    industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties.EFFECT_RADIUS,
                    effectRadius),
                secondaryTargetIds);
            playSound(IMPACT_SOUND, 0.5F, 0.5F);
        }
        setDead();
    }

    private void applyDirectHit(Entity target) {
        if (!getSpellOwnerId().equals(target.getUniqueID()) && SpellDamage.canAffect(this, target)) {
            SpellDamage
                .attackIndirectProjectile(SpellIds.SPARK_BOMB, this, this, target, directDamage, SpellDamageType.SHOCK);
        }
    }

    @SuppressWarnings("unchecked")
    private List<Integer> applySecondaryHits(Entity directTarget) {
        List<Integer> targetIds = new ArrayList<>();
        if (effectRadius <= 0 || secondaryMaxTargets <= 0) {
            return targetIds;
        }
        AxisAlignedBB area = AxisAlignedBB.getBoundingBox(
            posX - effectRadius,
            posY - effectRadius,
            posZ - effectRadius,
            posX + effectRadius,
            posY + effectRadius,
            posZ + effectRadius);
        List<EntityLivingBase> candidates = worldObj.getEntitiesWithinAABB(EntityLivingBase.class, area);
        double radiusSquared = effectRadius * effectRadius;
        for (EntityLivingBase target : candidates) {
            if (targetIds.size() >= secondaryMaxTargets) {
                break;
            }
            if (target == directTarget || getSpellOwnerId().equals(target.getUniqueID())
                || target.getDistanceSq(posX, posY, posZ) > radiusSquared
                || target instanceof EntityPlayer player && player.capabilities.isCreativeMode
                || !SpellDamage.canAffect(this, target)) {
                continue;
            }
            target.playSound(CHAIN_SOUND, 1, rand.nextFloat() * 0.4F + 1.5F);
            SpellDamage.attackIndirect(SpellIds.SPARK_BOMB, this, this, target, splashDamage, SpellDamageType.SHOCK);
            targetIds.add(target.getEntityId());
        }
        return targetIds;
    }

    private void setStats(SparkBombStats stats) {
        directDamage = requireFloat(stats.getDirectDamage(), DIRECT_DAMAGE_KEY);
        effectRadius = requireDouble(stats.getEffectRadius(), EFFECT_RADIUS_KEY);
        secondaryMaxTargets = requireInteger(stats.getSecondaryMaxTargets(), SECONDARY_MAX_TARGETS_KEY);
        splashDamage = requireFloat(stats.getSplashDamage(), SPLASH_DAMAGE_KEY);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setFloat(DIRECT_DAMAGE_KEY, directDamage);
        compound.setDouble(EFFECT_RADIUS_KEY, effectRadius);
        compound.setInteger(SECONDARY_MAX_TARGETS_KEY, secondaryMaxTargets);
        compound.setFloat(SPLASH_DAMAGE_KEY, splashDamage);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        directDamage = requireFloat(compound.getFloat(DIRECT_DAMAGE_KEY), DIRECT_DAMAGE_KEY);
        effectRadius = requireDouble(compound.getDouble(EFFECT_RADIUS_KEY), EFFECT_RADIUS_KEY);
        secondaryMaxTargets = requireInteger(compound.getInteger(SECONDARY_MAX_TARGETS_KEY), SECONDARY_MAX_TARGETS_KEY);
        splashDamage = requireFloat(compound.getFloat(SPLASH_DAMAGE_KEY), SPLASH_DAMAGE_KEY);
    }

    @Override
    protected void writeBombSpawnData(ByteBuf buffer) {
        buffer.writeFloat(directDamage);
        buffer.writeDouble(effectRadius);
        buffer.writeInt(secondaryMaxTargets);
        buffer.writeFloat(splashDamage);
    }

    @Override
    protected void readBombSpawnData(ByteBuf buffer) {
        directDamage = requireFloat(buffer.readFloat(), DIRECT_DAMAGE_KEY);
        effectRadius = requireDouble(buffer.readDouble(), EFFECT_RADIUS_KEY);
        secondaryMaxTargets = requireInteger(buffer.readInt(), SECONDARY_MAX_TARGETS_KEY);
        splashDamage = requireFloat(buffer.readFloat(), SPLASH_DAMAGE_KEY);
    }

    public float getDirectDamage() {
        return directDamage;
    }

    public double getEffectRadius() {
        return effectRadius;
    }

    public int getSecondaryMaxTargets() {
        return secondaryMaxTargets;
    }

    public float getSplashDamage() {
        return splashDamage;
    }

    private static float requireFloat(double value, String name) {
        if (value < 0 || value > Float.MAX_VALUE || !Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be a non-negative finite float");
        }
        return (float) value;
    }

    private static double requireDouble(double value, String name) {
        if (value < 0 || !Double.isFinite(value)) {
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
