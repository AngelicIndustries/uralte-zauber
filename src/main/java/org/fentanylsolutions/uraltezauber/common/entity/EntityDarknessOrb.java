package org.fentanylsolutions.uraltezauber.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import io.netty.buffer.ByteBuf;

/** Official slow, no-gravity projectile which damages and withers its target. */
public final class EntityDarknessOrb extends EntityMagicProjectile {

    public static final int LIFETIME = 60;

    private static final String DAMAGE_KEY = "damage";
    private static final String EFFECT_DURATION_KEY = "effectDuration";
    private static final String EFFECT_STRENGTH_KEY = "effectStrength";
    private static final String HIT_SOUND = UralteZauber.MODID + ":entity.darkness_orb.hit";

    private float damage = 8;
    private int effectDuration = 150;
    private int effectStrength = 1;

    public EntityDarknessOrb(World world) {
        super(world);
    }

    public EntityDarknessOrb(World world, EntityLivingBase caster, float damage, int effectDuration,
        int effectStrength) {
        super(world, caster);
        setStats(damage, effectDuration, effectStrength);
    }

    public EntityDarknessOrb(World world, OwnerIdentity owner, double x, double y, double z, float damage,
        int effectDuration, int effectStrength) {
        super(world, owner, x, y, z);
        setStats(damage, effectDuration, effectStrength);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (worldObj.isRemote) {
            UralteZauber.proxy.spawnDarknessOrbTrail(this);
        }

        // EntityThrowable applies 0.99 air drag; the original orb cancels it so
        // its configured range remains distance divided by its 60-tick lifetime.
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
            Entity target = impact.entityHit;
            if (target != null && !SpellDamage.isImmune(SpellDamageType.WITHER, target)
                && SpellDamage.canAffect(this, target)) {
                SpellDamage.attackIndirectProjectile(
                    SpellIds.DARKNESS_ORB,
                    this,
                    this,
                    target,
                    damage,
                    SpellDamageType.WITHER);
                if (effectDuration > 0 && target instanceof EntityLivingBase living) {
                    living.addPotionEffect(new PotionEffect(Potion.wither.id, effectDuration, effectStrength));
                }
                playSound(HIT_SOUND, 1, 1.2F / (rand.nextFloat() * 0.2F + 0.9F));
            }
        }
        setDead();
    }

    @Override
    public boolean canRenderOnFire() {
        return false;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setFloat(DAMAGE_KEY, damage);
        compound.setInteger(EFFECT_DURATION_KEY, effectDuration);
        compound.setInteger(EFFECT_STRENGTH_KEY, effectStrength);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        setStats(
            compound.getFloat(DAMAGE_KEY),
            compound.getInteger(EFFECT_DURATION_KEY),
            compound.getInteger(EFFECT_STRENGTH_KEY));
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        super.writeSpawnData(buffer);
        buffer.writeFloat(damage);
        buffer.writeInt(effectDuration);
        buffer.writeInt(effectStrength);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        super.readSpawnData(buffer);
        setStats(buffer.readFloat(), buffer.readInt(), buffer.readInt());
    }

    public float getSpellDamage() {
        return damage;
    }

    public int getEffectDuration() {
        return effectDuration;
    }

    public int getEffectStrength() {
        return effectStrength;
    }

    private void setStats(float resolvedDamage, int resolvedEffectDuration, int resolvedEffectStrength) {
        damage = requireNonNegativeFinite(resolvedDamage, DAMAGE_KEY);
        effectDuration = requireNonNegative(resolvedEffectDuration, EFFECT_DURATION_KEY);
        effectStrength = requireNonNegative(resolvedEffectStrength, EFFECT_STRENGTH_KEY);
    }

    private static int requireNonNegative(int value, String name) {
        if (value < 0) {
            throw new IllegalArgumentException(name + " must be non-negative");
        }
        return value;
    }
}
