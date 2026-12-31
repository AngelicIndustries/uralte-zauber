package industries.angelic.uraltezauber.common.entity;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.api.damage.SpellDamageType;
import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.PoisonBombStats;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import io.netty.buffer.ByteBuf;

/** Official direct and splash poison behavior for the thrown Poison Bomb. */
public final class EntityPoisonBomb extends EntityBomb {

    private static final String DIRECT_DAMAGE_KEY = "directDamage";
    private static final String SPLASH_DAMAGE_KEY = "splashDamage";
    private static final String EFFECT_RADIUS_KEY = "effectRadius";
    private static final String DIRECT_EFFECT_DURATION_KEY = "directEffectDuration";
    private static final String DIRECT_EFFECT_STRENGTH_KEY = "directEffectStrength";
    private static final String SPLASH_EFFECT_DURATION_KEY = "splashEffectDuration";
    private static final String SPLASH_EFFECT_STRENGTH_KEY = "splashEffectStrength";
    private static final String SMASH_SOUND = "uraltezauber:entity.poison_bomb.smash";
    private static final String POISON_SOUND = "uraltezauber:entity.poison_bomb.poison";

    private float directDamage;
    private float splashDamage;
    private double effectRadius;
    private int directEffectDuration;
    private int directEffectStrength;
    private int splashEffectDuration;
    private int splashEffectStrength;

    public EntityPoisonBomb(World world) {
        super(world);
    }

    public EntityPoisonBomb(World world, EntityLivingBase caster, PoisonBombStats stats) {
        super(world, caster, stats.getRange(), (float) stats.getBlastMultiplier());
        setStats(stats);
    }

    EntityPoisonBomb(World world, EntityLivingBase caster, double range, float directDamage, float splashDamage,
        double effectRadius, int directEffectDuration, int directEffectStrength, int splashEffectDuration,
        int splashEffectStrength, float blastMultiplier) {
        super(world, caster, range, blastMultiplier);
        this.directDamage = requireFloat(directDamage, DIRECT_DAMAGE_KEY);
        this.splashDamage = requireFloat(splashDamage, SPLASH_DAMAGE_KEY);
        this.effectRadius = requireDouble(effectRadius, EFFECT_RADIUS_KEY);
        this.directEffectDuration = requireInteger(directEffectDuration, DIRECT_EFFECT_DURATION_KEY);
        this.directEffectStrength = requireInteger(directEffectStrength, DIRECT_EFFECT_STRENGTH_KEY);
        this.splashEffectDuration = requireInteger(splashEffectDuration, SPLASH_EFFECT_DURATION_KEY);
        this.splashEffectStrength = requireInteger(splashEffectStrength, SPLASH_EFFECT_STRENGTH_KEY);
    }

    public EntityPoisonBomb(World world, OwnerIdentity owner, double x, double y, double z, Vec3 direction,
        PoisonBombStats stats) {
        super(world, owner, x, y, z, direction, stats.getRange(), (float) stats.getBlastMultiplier());
        setStats(stats);
    }

    public EntityPoisonBomb(World world, OwnerIdentity owner, double x, double y, double z, PoisonBombStats stats) {
        super(world, owner, x, y, z, (float) stats.getBlastMultiplier());
        setStats(stats);
    }

    @Override
    protected void onImpact(MovingObjectPosition impact) {
        if (!worldObj.isRemote) {
            Entity directTarget = impact.entityHit;
            applyDirectHit(directTarget);
            applySplash(directTarget);
            UralteZauberNetwork.sendBombEffect(
                SpellIds.POISON_BOMB,
                this,
                visualScale(
                    SpellIds.POISON_BOMB,
                    industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties.EFFECT_RADIUS,
                    effectRadius));
            playSound(SMASH_SOUND, 1.5F, rand.nextFloat() * 0.4F + 0.6F);
            playSound(POISON_SOUND, 1.2F, 1);
        }
        setDead();
    }

    private void applyDirectHit(Entity target) {
        if (target == null || !SpellDamage.canAffect(this, target)) {
            return;
        }
        SpellDamage.attackIndirectProjectileIgnoringImmunity(
            SpellIds.POISON_BOMB,
            this,
            this,
            target,
            directDamage,
            SpellDamageType.POISON);
        if (target instanceof EntityLivingBase living && !SpellDamage.isImmune(SpellDamageType.POISON, living)) {
            living.addPotionEffect(new PotionEffect(Potion.poison.id, directEffectDuration, directEffectStrength));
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
                || SpellDamage.isImmune(SpellDamageType.POISON, target)
                || !SpellDamage.canAffect(this, target)) {
                continue;
            }
            SpellDamage.attackIndirect(SpellIds.POISON_BOMB, this, this, target, splashDamage, SpellDamageType.POISON);
            target.addPotionEffect(new PotionEffect(Potion.poison.id, splashEffectDuration, splashEffectStrength));
        }
    }

    private void setStats(PoisonBombStats stats) {
        directDamage = requireFloat(stats.getDirectDamage(), DIRECT_DAMAGE_KEY);
        splashDamage = requireFloat(stats.getSplashDamage(), SPLASH_DAMAGE_KEY);
        effectRadius = requireDouble(stats.getEffectRadius(), EFFECT_RADIUS_KEY);
        directEffectDuration = requireInteger(stats.getDirectEffectDuration(), DIRECT_EFFECT_DURATION_KEY);
        directEffectStrength = requireInteger(stats.getDirectEffectStrength(), DIRECT_EFFECT_STRENGTH_KEY);
        splashEffectDuration = requireInteger(stats.getSplashEffectDuration(), SPLASH_EFFECT_DURATION_KEY);
        splashEffectStrength = requireInteger(stats.getSplashEffectStrength(), SPLASH_EFFECT_STRENGTH_KEY);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setFloat(DIRECT_DAMAGE_KEY, directDamage);
        compound.setFloat(SPLASH_DAMAGE_KEY, splashDamage);
        compound.setDouble(EFFECT_RADIUS_KEY, effectRadius);
        compound.setInteger(DIRECT_EFFECT_DURATION_KEY, directEffectDuration);
        compound.setInteger(DIRECT_EFFECT_STRENGTH_KEY, directEffectStrength);
        compound.setInteger(SPLASH_EFFECT_DURATION_KEY, splashEffectDuration);
        compound.setInteger(SPLASH_EFFECT_STRENGTH_KEY, splashEffectStrength);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        directDamage = requireFloat(compound.getFloat(DIRECT_DAMAGE_KEY), DIRECT_DAMAGE_KEY);
        splashDamage = requireFloat(compound.getFloat(SPLASH_DAMAGE_KEY), SPLASH_DAMAGE_KEY);
        effectRadius = requireDouble(compound.getDouble(EFFECT_RADIUS_KEY), EFFECT_RADIUS_KEY);
        directEffectDuration = requireInteger(
            compound.getInteger(DIRECT_EFFECT_DURATION_KEY),
            DIRECT_EFFECT_DURATION_KEY);
        directEffectStrength = requireInteger(
            compound.getInteger(DIRECT_EFFECT_STRENGTH_KEY),
            DIRECT_EFFECT_STRENGTH_KEY);
        splashEffectDuration = requireInteger(
            compound.getInteger(SPLASH_EFFECT_DURATION_KEY),
            SPLASH_EFFECT_DURATION_KEY);
        splashEffectStrength = requireInteger(
            compound.getInteger(SPLASH_EFFECT_STRENGTH_KEY),
            SPLASH_EFFECT_STRENGTH_KEY);
    }

    @Override
    protected void writeBombSpawnData(ByteBuf buffer) {
        buffer.writeFloat(directDamage);
        buffer.writeFloat(splashDamage);
        buffer.writeDouble(effectRadius);
        buffer.writeInt(directEffectDuration);
        buffer.writeInt(directEffectStrength);
        buffer.writeInt(splashEffectDuration);
        buffer.writeInt(splashEffectStrength);
    }

    @Override
    protected void readBombSpawnData(ByteBuf buffer) {
        directDamage = requireFloat(buffer.readFloat(), DIRECT_DAMAGE_KEY);
        splashDamage = requireFloat(buffer.readFloat(), SPLASH_DAMAGE_KEY);
        effectRadius = requireDouble(buffer.readDouble(), EFFECT_RADIUS_KEY);
        directEffectDuration = requireInteger(buffer.readInt(), DIRECT_EFFECT_DURATION_KEY);
        directEffectStrength = requireInteger(buffer.readInt(), DIRECT_EFFECT_STRENGTH_KEY);
        splashEffectDuration = requireInteger(buffer.readInt(), SPLASH_EFFECT_DURATION_KEY);
        splashEffectStrength = requireInteger(buffer.readInt(), SPLASH_EFFECT_STRENGTH_KEY);
    }

    public float getDirectDamage() {
        return directDamage;
    }

    public float getSplashDamage() {
        return splashDamage;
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
