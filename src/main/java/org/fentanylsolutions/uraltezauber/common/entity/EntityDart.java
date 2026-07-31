package org.fentanylsolutions.uraltezauber.common.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import io.netty.buffer.ByteBuf;

public final class EntityDart extends EntityMagicArrow {

    private static final String DAMAGE_KEY = "damage";
    private static final String DURATION_KEY = "effectDuration";
    private static final String STRENGTH_KEY = "effectStrength";
    private static final String IMPACT_SIDE_KEY = "impactSide";
    private static final String ENTITY_HIT_SOUND = UralteZauber.MODID + ":entity.dart.hit";
    private static final String BLOCK_HIT_SOUND = UralteZauber.MODID + ":entity.dart.hit_block";
    private static final int DESPAWN_STATUS_BASE = 40;
    private static final int BLOCK_SIDE_COUNT = 6;

    private float damage;
    private int effectDuration;
    private int effectStrength;
    private int impactSide = -1;

    public EntityDart(World world) {
        super(world);
    }

    public EntityDart(World world, EntityLivingBase caster, float damage, int effectDuration, int effectStrength) {
        super(world, caster);
        this.damage = requireNonNegativeFinite(damage);
        this.effectDuration = requireNonNegative(effectDuration, DURATION_KEY);
        this.effectStrength = requireNonNegative(effectStrength, STRENGTH_KEY);
    }

    public EntityDart(World world, OwnerIdentity owner, float damage, int effectDuration, int effectStrength) {
        super(world, owner);
        this.damage = requireNonNegativeFinite(damage);
        this.effectDuration = requireNonNegative(effectDuration, DURATION_KEY);
        this.effectStrength = requireNonNegative(effectStrength, STRENGTH_KEY);
    }

    @Override
    protected ResourceLocation getSpellId() {
        return SpellIds.DART;
    }

    @Override
    protected float getSpellDamage() {
        return damage;
    }

    @Override
    protected void onLivingHit(EntityLivingBase target) {
        target.addPotionEffect(new PotionEffect(Potion.weakness.id, effectDuration, effectStrength));
        playSound(ENTITY_HIT_SOUND, 1, impactPitch());
    }

    @Override
    protected void onBlockHit(MovingObjectPosition hit) {
        impactSide = hit.sideHit;
        if (!worldObj.isRemote) {
            playSound(BLOCK_HIT_SOUND, 1, impactPitch());
        }
    }

    @Override
    protected void tickInAir() {
        if (worldObj.isRemote) {
            UralteZauber.proxy.spawnDartTrail(this);
        }
    }

    @Override
    protected void tickInGround() {
        if (!worldObj.isRemote && getTicksInGround() > 60) {
            if (impactSide >= 0 && impactSide < BLOCK_SIDE_COUNT) {
                worldObj.setEntityState(this, (byte) (DESPAWN_STATUS_BASE + impactSide));
            }
            setDead();
        }
    }

    @Override
    public void handleHealthUpdate(byte status) {
        int despawnSide = status - DESPAWN_STATUS_BASE;
        if (despawnSide >= 0 && despawnSide < BLOCK_SIDE_COUNT) {
            UralteZauber.proxy.spawnDartDespawn(this, despawnSide);
            return;
        }
        super.handleHealthUpdate(status);
    }

    @Override
    protected void writeSpellData(NBTTagCompound compound) {
        compound.setFloat(DAMAGE_KEY, damage);
        compound.setInteger(DURATION_KEY, effectDuration);
        compound.setInteger(STRENGTH_KEY, effectStrength);
        compound.setByte(IMPACT_SIDE_KEY, (byte) impactSide);
    }

    @Override
    protected void readSpellData(NBTTagCompound compound) {
        damage = requireNonNegativeFinite(compound.getFloat(DAMAGE_KEY));
        effectDuration = requireNonNegative(compound.getInteger(DURATION_KEY), DURATION_KEY);
        effectStrength = requireNonNegative(compound.getInteger(STRENGTH_KEY), STRENGTH_KEY);
        impactSide = compound.hasKey(IMPACT_SIDE_KEY) ? compound.getByte(IMPACT_SIDE_KEY) : -1;
    }

    @Override
    protected void writeSpellSpawnData(ByteBuf buffer) {
        buffer.writeFloat(damage);
        buffer.writeInt(effectDuration);
        buffer.writeInt(effectStrength);
    }

    @Override
    protected void readSpellSpawnData(ByteBuf buffer) {
        damage = requireNonNegativeFinite(buffer.readFloat());
        effectDuration = requireNonNegative(buffer.readInt(), DURATION_KEY);
        effectStrength = requireNonNegative(buffer.readInt(), STRENGTH_KEY);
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

    private float impactPitch() {
        return 1.2F / (rand.nextFloat() * 0.2F + 0.9F);
    }

    private static float requireNonNegativeFinite(float value) {
        if (!Float.isFinite(value) || value < 0) {
            throw new IllegalArgumentException(DAMAGE_KEY + " must be a non-negative finite number");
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
