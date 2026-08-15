package org.fentanylsolutions.uraltezauber.common.entity;

import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.spell.BlizzardStats;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import io.netty.buffer.ByteBuf;

/** Stationary sphere of swirling snow which damages enemies and chills everyone inside. */
public final class EntityBlizzard extends EntityMagicConstruct {

    private static final String EFFECT_RADIUS_KEY = "effectRadius";
    private static final String DAMAGE_KEY = "damage";
    private static final String AMBIENT_SOUND = "uraltezauber:entity.blizzard.ambient";
    private static final float HEIGHT = 3;
    private static final int FROST_DURATION = 20;
    private static final int AMBIENT_SOUND_INTERVAL_TICKS = 120;

    private double effectRadius = 3;
    private float damage = 1;
    private transient boolean clientParticleRendererStarted;

    public EntityBlizzard(World world) {
        super(world);
        updateSize();
    }

    public EntityBlizzard(World world, OwnerIdentity owner, double x, double y, double z, BlizzardStats stats) {
        this(world);
        initializeConstruct(owner, stats.getDuration());
        effectRadius = requirePositiveFinite(stats.getEffectRadius(), EFFECT_RADIUS_KEY);
        damage = requireNonNegativeFiniteFloat(stats.getDamage(), DAMAGE_KEY);
        updateSize();
        setPosition(x, y, z);
    }

    EntityBlizzard(World world, OwnerIdentity owner, int lifetime, double effectRadius, float damage) {
        this(world);
        initializeConstruct(owner, lifetime);
        this.effectRadius = requirePositiveFinite(effectRadius, EFFECT_RADIUS_KEY);
        this.damage = requireNonNegativeFiniteFloat(damage, DAMAGE_KEY);
        updateSize();
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (isDead) {
            return;
        }
        if (worldObj.isRemote) {
            UralteZauber.proxy.spawnBlizzardParticles(this);
            return;
        }
        if (ticksExisted % AMBIENT_SOUND_INTERVAL_TICKS == 1) {
            worldObj.playSoundEffect(posX, posY, posZ, AMBIENT_SOUND, 1, 1);
        }
        affectTargets();
    }

    @SuppressWarnings("unchecked")
    private void affectTargets() {
        AxisAlignedBB area = AxisAlignedBB.getBoundingBox(
            posX - effectRadius,
            posY - effectRadius,
            posZ - effectRadius,
            posX + effectRadius,
            posY + effectRadius,
            posZ + effectRadius);
        List<EntityLivingBase> targets = worldObj.getEntitiesWithinAABB(EntityLivingBase.class, area);
        OwnerIdentity owner = getOwnerIdentity();
        for (EntityLivingBase target : targets) {
            if (isWithinRadius(target, posX, posY, posZ, effectRadius)) {
                affectTarget(owner, target);
            }
        }
    }

    boolean affectTarget(OwnerIdentity owner, EntityLivingBase target) {
        if (SpellDamage.isImmune(SpellDamageType.FROST, target)) {
            return false;
        }
        SpellDamage
            .attackIndirectWithoutKnockback(SpellIds.BLIZZARD, this, owner, target, damage, SpellDamageType.FROST);
        target.addPotionEffect(new PotionEffect(ModPotions.frost.id, FROST_DURATION, 0));
        return true;
    }

    static boolean isWithinRadius(EntityLivingBase target, double x, double y, double z, double radius) {
        double deltaX = target.posX - x;
        double deltaY = target.posY - y;
        double deltaZ = target.posZ - z;
        return deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ <= radius * radius;
    }

    @Override
    protected void writeConstructToNBT(NBTTagCompound compound) {
        compound.setDouble(EFFECT_RADIUS_KEY, effectRadius);
        compound.setFloat(DAMAGE_KEY, damage);
    }

    @Override
    protected void readConstructFromNBT(NBTTagCompound compound) {
        effectRadius = requirePositiveFinite(compound.getDouble(EFFECT_RADIUS_KEY), EFFECT_RADIUS_KEY);
        damage = requireNonNegativeFiniteFloat(compound.getFloat(DAMAGE_KEY), DAMAGE_KEY);
        updateSize();
    }

    @Override
    protected void writeConstructSpawnData(ByteBuf buffer) {
        buffer.writeDouble(effectRadius);
        buffer.writeFloat(damage);
    }

    @Override
    protected void readConstructSpawnData(ByteBuf buffer) {
        effectRadius = requirePositiveFinite(buffer.readDouble(), EFFECT_RADIUS_KEY);
        damage = requireNonNegativeFiniteFloat(buffer.readFloat(), DAMAGE_KEY);
        updateSize();
    }

    public double getEffectRadius() {
        return effectRadius;
    }

    public float getDamage() {
        return damage;
    }

    /** Claims creation of the single client-side renderer for this construct. */
    public boolean beginClientParticleRendering() {
        if (clientParticleRendererStarted) {
            return false;
        }
        clientParticleRendererStarted = true;
        return true;
    }

    private void updateSize() {
        setSize((float) (effectRadius * 2), HEIGHT);
    }

    private static double requirePositiveFinite(double value, String name) {
        if (value <= 0 || !Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be a positive finite number");
        }
        return value;
    }

    private static float requireNonNegativeFiniteFloat(double value, String name) {
        if (value < 0 || value > Float.MAX_VALUE || !Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be a non-negative finite float");
        }
        return (float) value;
    }
}
