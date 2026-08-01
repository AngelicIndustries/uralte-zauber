package org.fentanylsolutions.uraltezauber.common.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.spell.FrostSigilStats;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import io.netty.buffer.ByteBuf;

/** Permanent floor trap matching Wizardry 1.12's Frost Sigil mechanics. */
public final class EntityFrostSigil extends EntitySigil {

    private static final String EFFECT_DURATION_KEY = "effectDuration";
    private static final String EFFECT_STRENGTH_KEY = "effectStrength";
    private static final String TRIGGER_SOUND = "uraltezauber:entity.frost_sigil.trigger";

    private int effectDuration = 200;
    private int effectStrength = 1;

    public EntityFrostSigil(World world) {
        super(world);
    }

    public EntityFrostSigil(World world, OwnerIdentity owner, double x, double y, double z, FrostSigilStats stats) {
        this(world);
        initializeSigil(owner, stats.getEffectRadius(), (float) stats.getDamage());
        effectDuration = requireNonNegativeInteger(stats.getEffectDuration(), EFFECT_DURATION_KEY);
        effectStrength = requireNonNegativeInteger(stats.getEffectStrength(), EFFECT_STRENGTH_KEY);
        setPosition(x, y, z);
    }

    EntityFrostSigil(World world, OwnerIdentity owner, double effectRadius, float damage, int effectDuration,
        int effectStrength) {
        this(world);
        initializeSigil(owner, effectRadius, damage);
        this.effectDuration = requireNonNegativeInteger(effectDuration, EFFECT_DURATION_KEY);
        this.effectStrength = requireNonNegativeInteger(effectStrength, EFFECT_STRENGTH_KEY);
    }

    @Override
    protected boolean affectTarget(OwnerIdentity owner, EntityLivingBase target) {
        SpellDamage.attackIndirectWithoutKnockback(
            SpellIds.FROST_SIGIL,
            this,
            owner,
            target,
            getDamage(),
            SpellDamageType.FROST);
        if (!SpellDamage.isImmune(SpellDamageType.FROST, target)) {
            target.addPotionEffect(new PotionEffect(ModPotions.frost.id, effectDuration, effectStrength));
        }
        return true;
    }

    @Override
    protected void spawnAmbientParticle() {
        if (rand.nextInt(15) != 0) {
            return;
        }
        UralteZauber.proxy.spawnFrostSigilAmbientParticle(this);
    }

    @Override
    protected String getTriggerSound() {
        return TRIGGER_SOUND;
    }

    @Override
    protected void writeSigilToNBT(NBTTagCompound compound) {
        compound.setInteger(EFFECT_DURATION_KEY, effectDuration);
        compound.setInteger(EFFECT_STRENGTH_KEY, effectStrength);
    }

    @Override
    protected void readSigilFromNBT(NBTTagCompound compound) {
        effectDuration = requireNonNegativeInteger(compound.getInteger(EFFECT_DURATION_KEY), EFFECT_DURATION_KEY);
        effectStrength = requireNonNegativeInteger(compound.getInteger(EFFECT_STRENGTH_KEY), EFFECT_STRENGTH_KEY);
    }

    @Override
    protected void writeSigilSpawnData(ByteBuf buffer) {
        buffer.writeInt(effectDuration);
        buffer.writeInt(effectStrength);
    }

    @Override
    protected void readSigilSpawnData(ByteBuf buffer) {
        effectDuration = requireNonNegativeInteger(buffer.readInt(), EFFECT_DURATION_KEY);
        effectStrength = requireNonNegativeInteger(buffer.readInt(), EFFECT_STRENGTH_KEY);
    }

    public int getEffectDuration() {
        return effectDuration;
    }

    public int getEffectStrength() {
        return effectStrength;
    }
}
