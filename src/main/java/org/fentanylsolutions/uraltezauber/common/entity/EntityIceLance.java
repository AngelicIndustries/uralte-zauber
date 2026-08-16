package org.fentanylsolutions.uraltezauber.common.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.Facing;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import io.netty.buffer.ByteBuf;

/** Ballistic ice spear which freezes, knocks back, and overpenetrates targets. */
public final class EntityIceLance extends EntityMagicArrow {

    private static final String DAMAGE_KEY = "damage";
    private static final String DURATION_KEY = "effectDuration";
    private static final String STRENGTH_KEY = "effectStrength";
    private static final String KNOCKBACK_KEY = "knockbackStrength";
    private static final String ENTITY_HIT_SOUND = UralteZauber.MODID + ":entity.ice_lance.hit";
    private static final String BLOCK_HIT_SOUND = UralteZauber.MODID + ":entity.ice_lance.smash";
    private static final double IMPACT_EFFECT_OFFSET = 0.15;
    private static final double HORIZONTAL_KNOCKBACK_SCALE = 0.6000000238418579;

    private float damage;
    private int effectDuration;
    private int effectStrength;
    private float knockbackStrength;

    public EntityIceLance(World world) {
        super(world);
    }

    public EntityIceLance(World world, EntityLivingBase caster, float damage, int effectDuration, int effectStrength,
        float knockbackStrength) {
        super(world, caster);
        setResolvedProperties(damage, effectDuration, effectStrength, knockbackStrength);
    }

    public EntityIceLance(World world, OwnerIdentity owner, float damage, int effectDuration, int effectStrength,
        float knockbackStrength) {
        super(world, owner);
        setResolvedProperties(damage, effectDuration, effectStrength, knockbackStrength);
    }

    @Override
    protected ResourceLocation getSpellId() {
        return SpellIds.ICE_LANCE;
    }

    @Override
    protected float getSpellDamage() {
        return damage;
    }

    @Override
    protected SpellDamageType getSpellDamageType() {
        return SpellDamageType.FROST;
    }

    @Override
    protected boolean hasOverpenetration() {
        return true;
    }

    @Override
    protected void onLivingHit(EntityLivingBase target) {
        if (!SpellDamage.isImmune(SpellDamageType.FROST, target)) {
            target.addPotionEffect(new PotionEffect(ModPotions.frost.id, effectDuration, effectStrength));
        }
        applyKnockback(target, motionX, motionZ, knockbackStrength);
        playSound(ENTITY_HIT_SOUND, 1, 1.2F / (rand.nextFloat() * 0.2F + 0.9F));
    }

    @Override
    protected void onBlockHit(MovingObjectPosition hit) {
        playSound(BLOCK_HIT_SOUND, 1, rand.nextFloat() * 0.4F + 1.2F);
        UralteZauberNetwork.sendSpellEntityEffect(
            SpellIds.ICE_LANCE,
            this,
            hit.hitVec.xCoord + Facing.offsetsXForSide[hit.sideHit] * IMPACT_EFFECT_OFFSET,
            hit.hitVec.yCoord + Facing.offsetsYForSide[hit.sideHit] * IMPACT_EFFECT_OFFSET,
            hit.hitVec.zCoord + Facing.offsetsZForSide[hit.sideHit] * IMPACT_EFFECT_OFFSET);
    }

    @Override
    public boolean canRenderOnFire() {
        return false;
    }

    @Override
    protected void writeSpellData(NBTTagCompound compound) {
        compound.setFloat(DAMAGE_KEY, damage);
        compound.setInteger(DURATION_KEY, effectDuration);
        compound.setInteger(STRENGTH_KEY, effectStrength);
        compound.setFloat(KNOCKBACK_KEY, knockbackStrength);
    }

    @Override
    protected void readSpellData(NBTTagCompound compound) {
        setResolvedProperties(
            compound.getFloat(DAMAGE_KEY),
            compound.getInteger(DURATION_KEY),
            compound.getInteger(STRENGTH_KEY),
            compound.getFloat(KNOCKBACK_KEY));
    }

    @Override
    protected void writeSpellSpawnData(ByteBuf buffer) {
        buffer.writeFloat(damage);
        buffer.writeInt(effectDuration);
        buffer.writeInt(effectStrength);
        buffer.writeFloat(knockbackStrength);
    }

    @Override
    protected void readSpellSpawnData(ByteBuf buffer) {
        setResolvedProperties(buffer.readFloat(), buffer.readInt(), buffer.readInt(), buffer.readFloat());
    }

    float getResolvedDamage() {
        return damage;
    }

    int getResolvedEffectDuration() {
        return effectDuration;
    }

    int getResolvedEffectStrength() {
        return effectStrength;
    }

    float getResolvedKnockbackStrength() {
        return knockbackStrength;
    }

    static void applyKnockback(EntityLivingBase target, double motionX, double motionZ, float strength) {
        float horizontalSpeed = MathHelper.sqrt_double(motionX * motionX + motionZ * motionZ);
        if (strength > 0 && horizontalSpeed > 0) {
            target.addVelocity(
                motionX * strength * HORIZONTAL_KNOCKBACK_SCALE / horizontalSpeed,
                0.1,
                motionZ * strength * HORIZONTAL_KNOCKBACK_SCALE / horizontalSpeed);
        }
    }

    private void setResolvedProperties(float resolvedDamage, int resolvedDuration, int resolvedStrength,
        float resolvedKnockback) {
        damage = requireNonNegativeFinite(resolvedDamage, DAMAGE_KEY);
        effectDuration = requireNonNegative(resolvedDuration, DURATION_KEY);
        effectStrength = requireNonNegative(resolvedStrength, STRENGTH_KEY);
        knockbackStrength = requireNonNegativeFinite(resolvedKnockback, KNOCKBACK_KEY);
    }

    private static float requireNonNegativeFinite(float value, String name) {
        if (!Float.isFinite(value) || value < 0) {
            throw new IllegalArgumentException(name + " must be a non-negative finite number");
        }
        return value;
    }

    private static int requireNonNegative(int value, String name) {
        if (value < 0) {
            throw new IllegalArgumentException(name + " must be non-negative");
        }
        return value;
    }
}
