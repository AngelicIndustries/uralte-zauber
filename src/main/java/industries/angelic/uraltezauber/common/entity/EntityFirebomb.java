package industries.angelic.uraltezauber.common.entity;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.api.damage.SpellDamageType;
import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.FirebombStats;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import io.netty.buffer.ByteBuf;

/** Official 1.12 Firebomb impact, splash, ignition, and persistence behavior. */
public final class EntityFirebomb extends EntityBomb {

    private static final String DIRECT_DAMAGE_KEY = "directDamage";
    private static final String SPLASH_DAMAGE_KEY = "splashDamage";
    private static final String BLAST_RADIUS_KEY = "blastRadius";
    private static final String BURN_DURATION_KEY = "burnDuration";
    private static final String SMASH_SOUND = "uraltezauber:entity.firebomb.smash";
    private static final String FIRE_SOUND = "uraltezauber:entity.firebomb.fire";

    private float directDamage;
    private float splashDamage;
    private double blastRadius;
    private int burnDuration;

    public EntityFirebomb(World world) {
        super(world);
    }

    public EntityFirebomb(World world, EntityLivingBase caster, FirebombStats stats) {
        super(world, caster, stats.getRange(), (float) stats.getBlastMultiplier());
        setStats(stats);
    }

    EntityFirebomb(World world, EntityLivingBase caster, double range, float directDamage, float splashDamage,
        double blastRadius, float blastMultiplier, int burnDuration) {
        super(world, caster, range, blastMultiplier);
        this.directDamage = requireFloat(directDamage, DIRECT_DAMAGE_KEY);
        this.splashDamage = requireFloat(splashDamage, SPLASH_DAMAGE_KEY);
        this.blastRadius = requireDouble(blastRadius, BLAST_RADIUS_KEY);
        this.burnDuration = requireInteger(burnDuration, BURN_DURATION_KEY);
    }

    public EntityFirebomb(World world, OwnerIdentity owner, double x, double y, double z, Vec3 direction,
        FirebombStats stats) {
        super(world, owner, x, y, z, direction, stats.getRange(), (float) stats.getBlastMultiplier());
        setStats(stats);
    }

    public EntityFirebomb(World world, OwnerIdentity owner, double x, double y, double z, FirebombStats stats) {
        super(world, owner, x, y, z, (float) stats.getBlastMultiplier());
        setStats(stats);
    }

    @Override
    protected void onImpact(MovingObjectPosition impact) {
        if (!worldObj.isRemote) {
            Entity entityHit = impact.entityHit;
            applyDirectHit(entityHit);
            applySplash(entityHit);
            UralteZauberNetwork.sendBombEffect(
                SpellIds.FIREBOMB,
                this,
                visualScale(
                    SpellIds.FIREBOMB,
                    industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties.BLAST_RADIUS,
                    blastRadius));
            playSound(SMASH_SOUND, 1.5F, rand.nextFloat() * 0.4F + 0.6F);
            playSound(FIRE_SOUND, 1, 1);
        }
        setDead();
    }

    private void applyDirectHit(Entity target) {
        if (target == null || !SpellDamage.canAffect(this, target)) {
            return;
        }
        SpellDamage.attackIndirectProjectile(SpellIds.FIREBOMB, this, this, target, directDamage, SpellDamageType.FIRE);
        igniteIfPossible(target);
    }

    @SuppressWarnings("unchecked")
    private void applySplash(Entity directTarget) {
        if (blastRadius <= 0) {
            return;
        }
        AxisAlignedBB area = AxisAlignedBB.getBoundingBox(
            posX - blastRadius,
            posY - blastRadius,
            posZ - blastRadius,
            posX + blastRadius,
            posY + blastRadius,
            posZ + blastRadius);
        List<EntityLivingBase> targets = worldObj.getEntitiesWithinAABB(EntityLivingBase.class, area);
        double radiusSquared = blastRadius * blastRadius;
        for (EntityLivingBase target : targets) {
            if (target != directTarget && !getSpellOwnerId().equals(target.getUniqueID())
                && target.getDistanceSq(posX, posY, posZ) <= radiusSquared
                && !SpellDamage.isImmune(SpellDamageType.FIRE, target)
                && SpellDamage.canAffect(this, target)) {
                SpellDamage.attackIndirect(SpellIds.FIREBOMB, this, this, target, splashDamage, SpellDamageType.FIRE);
                if (burnDuration > 0 && target.isEntityAlive()) {
                    target.setFire(burnDuration);
                }
            }
        }
    }

    private void igniteIfPossible(Entity target) {
        if (burnDuration > 0 && target.isEntityAlive() && !SpellDamage.isImmune(SpellDamageType.FIRE, target)) {
            target.setFire(burnDuration);
        }
    }

    private void setStats(FirebombStats stats) {
        directDamage = requireFloat(stats.getDirectDamage(), DIRECT_DAMAGE_KEY);
        splashDamage = requireFloat(stats.getSplashDamage(), SPLASH_DAMAGE_KEY);
        blastRadius = requireDouble(stats.getBlastRadius(), BLAST_RADIUS_KEY);
        burnDuration = requireInteger(stats.getBurnDuration(), BURN_DURATION_KEY);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setFloat(DIRECT_DAMAGE_KEY, directDamage);
        compound.setFloat(SPLASH_DAMAGE_KEY, splashDamage);
        compound.setDouble(BLAST_RADIUS_KEY, blastRadius);
        compound.setInteger(BURN_DURATION_KEY, burnDuration);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        directDamage = requireFloat(compound.getFloat(DIRECT_DAMAGE_KEY), DIRECT_DAMAGE_KEY);
        splashDamage = requireFloat(compound.getFloat(SPLASH_DAMAGE_KEY), SPLASH_DAMAGE_KEY);
        blastRadius = requireDouble(compound.getDouble(BLAST_RADIUS_KEY), BLAST_RADIUS_KEY);
        burnDuration = requireInteger(compound.getInteger(BURN_DURATION_KEY), BURN_DURATION_KEY);
    }

    @Override
    protected void writeBombSpawnData(ByteBuf buffer) {
        buffer.writeFloat(directDamage);
        buffer.writeFloat(splashDamage);
        buffer.writeDouble(blastRadius);
        buffer.writeInt(burnDuration);
    }

    @Override
    protected void readBombSpawnData(ByteBuf buffer) {
        directDamage = requireFloat(buffer.readFloat(), DIRECT_DAMAGE_KEY);
        splashDamage = requireFloat(buffer.readFloat(), SPLASH_DAMAGE_KEY);
        blastRadius = requireDouble(buffer.readDouble(), BLAST_RADIUS_KEY);
        burnDuration = requireInteger(buffer.readInt(), BURN_DURATION_KEY);
    }

    public float getDirectDamage() {
        return directDamage;
    }

    public float getSplashDamage() {
        return splashDamage;
    }

    public double getBlastRadius() {
        return blastRadius;
    }

    public int getBurnDuration() {
        return burnDuration;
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
