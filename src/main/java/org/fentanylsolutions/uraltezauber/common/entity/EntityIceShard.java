package org.fentanylsolutions.uraltezauber.common.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.Facing;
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

/** Reusable ballistic ice projectile matching Wizardry 1.12's Ice Shard. */
public final class EntityIceShard extends EntityMagicArrow {

    private static final String DAMAGE_KEY = "damage";
    private static final String DURATION_KEY = "effectDuration";
    private static final String STRENGTH_KEY = "effectStrength";
    private static final String ENTITY_HIT_SOUND = UralteZauber.MODID + ":entity.ice_shard.hit";
    private static final String BLOCK_HIT_SOUND = UralteZauber.MODID + ":entity.ice_shard.smash";
    private static final double IMPACT_EFFECT_OFFSET = 0.15;

    private float damage;
    private int effectDuration;
    private int effectStrength;

    public EntityIceShard(World world) {
        super(world);
    }

    public EntityIceShard(World world, EntityLivingBase caster, float damage, int effectDuration, int effectStrength) {
        super(world, caster);
        setResolvedProperties(damage, effectDuration, effectStrength);
    }

    public EntityIceShard(World world, OwnerIdentity owner, float damage, int effectDuration, int effectStrength) {
        super(world, owner);
        setResolvedProperties(damage, effectDuration, effectStrength);
    }

    @Override
    protected ResourceLocation getSpellId() {
        return SpellIds.ICE_SHARD;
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
    protected void onLivingHit(EntityLivingBase target) {
        if (!SpellDamage.isImmune(SpellDamageType.FROST, target)) {
            target.addPotionEffect(new PotionEffect(ModPotions.frost.id, effectDuration, effectStrength));
        }
        playSound(ENTITY_HIT_SOUND, 1, 1.2F / (rand.nextFloat() * 0.2F + 0.9F));
    }

    @Override
    protected void onBlockHit(MovingObjectPosition hit) {
        playSound(BLOCK_HIT_SOUND, 1, rand.nextFloat() * 0.4F + 1.2F);
        UralteZauberNetwork.sendSpellEntityEffect(
            SpellIds.ICE_SHARD,
            this,
            hit.hitVec.xCoord + Facing.offsetsXForSide[hit.sideHit] * IMPACT_EFFECT_OFFSET,
            hit.hitVec.yCoord + Facing.offsetsYForSide[hit.sideHit] * IMPACT_EFFECT_OFFSET,
            hit.hitVec.zCoord + Facing.offsetsZForSide[hit.sideHit] * IMPACT_EFFECT_OFFSET);
        setDead();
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
    }

    @Override
    protected void readSpellData(NBTTagCompound compound) {
        setResolvedProperties(
            compound.getFloat(DAMAGE_KEY),
            compound.getInteger(DURATION_KEY),
            compound.getInteger(STRENGTH_KEY));
    }

    @Override
    protected void writeSpellSpawnData(ByteBuf buffer) {
        buffer.writeFloat(damage);
        buffer.writeInt(effectDuration);
        buffer.writeInt(effectStrength);
    }

    @Override
    protected void readSpellSpawnData(ByteBuf buffer) {
        setResolvedProperties(buffer.readFloat(), buffer.readInt(), buffer.readInt());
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

    private void setResolvedProperties(float resolvedDamage, int resolvedDuration, int resolvedStrength) {
        damage = requireNonNegativeFinite(resolvedDamage, DAMAGE_KEY);
        effectDuration = requireNonNegative(resolvedDuration, DURATION_KEY);
        effectStrength = requireNonNegative(resolvedStrength, STRENGTH_KEY);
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
