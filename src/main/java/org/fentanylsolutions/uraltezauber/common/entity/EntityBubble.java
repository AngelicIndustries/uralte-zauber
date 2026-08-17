package org.fentanylsolutions.uraltezauber.common.entity;

import java.lang.ref.WeakReference;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityGhast;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import io.netty.buffer.ByteBuf;

/** Finite magical bubble which carries one living target slowly upwards. */
public final class EntityBubble extends EntityMagicConstruct {

    private static final double ASCENT_PER_TICK = 0.03;
    private static final String POP_SOUND = "uraltezauber:entity.bubble.pop";
    private static final String ENTRAPMENT_AMBIENT_SOUND = "uraltezauber:entity.entrapment.ambient";
    private static final String ENTRAPMENT_VANISH_SOUND = "uraltezauber:entity.entrapment.vanish";
    private static final String DARK_ORB_KEY = "darkOrb";
    private static final String DAMAGE_INTERVAL_KEY = "damageInterval";
    private static final String DAMAGE_MULTIPLIER_KEY = "damageMultiplier";
    private static final String VISUAL_WIDTH_KEY = "visualWidth";
    private static final String VISUAL_HEIGHT_KEY = "visualHeight";
    private static final String FIXED_VISUAL_BOUNDS_KEY = "fixedVisualBounds";
    private static final String VISUAL_CENTER_OFFSET_KEY = "visualCenterOffset";
    private static final float DEFAULT_VISUAL_WIDTH = 0.6F;
    private static final float DEFAULT_VISUAL_HEIGHT = 1.8F;
    private static final float MAX_VISUAL_SIZE = 32;
    private static final float GHAST_VISUAL_WIDTH = 5.5F;
    private static final float GHAST_VISUAL_HEIGHT = 8.5F;
    private static final float GHAST_VISUAL_CENTER_OFFSET = 0.4F;
    private static final String TWILIGHT_NAGA_CLASS = "twilightforest.entity.boss.EntityTFNaga";
    private static final float TWILIGHT_NAGA_CENTER_CORRECTION = 0.17F;
    private static final float PIG_CENTER_CORRECTION = 0.15F;
    private static final int DEFAULT_DAMAGE_INTERVAL = 30;
    private static final float DEFAULT_DAMAGE_MULTIPLIER = 1;
    private static final int ENTRAPMENT_VANISH_LEAD_TICKS = 75;
    private static final int ENTRAPMENT_AMBIENT_INTERVAL_TICKS = 100;
    private static final int ENTRAPMENT_LAST_AMBIENT_TICK = 150;
    private static final int ENTRAPMENT_PARTICLE_COUNT = 5;

    private WeakReference<EntityLivingBase> rememberedRider;
    private boolean darkOrb;
    private int damageInterval = DEFAULT_DAMAGE_INTERVAL;
    private float damageMultiplier = DEFAULT_DAMAGE_MULTIPLIER;
    private float visualWidth = DEFAULT_VISUAL_WIDTH;
    private float visualHeight = DEFAULT_VISUAL_HEIGHT;
    private boolean fixedVisualBounds;
    private float visualCenterOffset;

    public EntityBubble(World world) {
        super(world);
        setSize(0.6F, 1.8F);
        // The visual may be much larger than this construct's deliberately
        // tiny logical bounds, particularly when carrying a ghast.
        ignoreFrustumCheck = true;
    }

    public EntityBubble(World world, OwnerIdentity owner, int lifetime) {
        this(world);
        initializeConstruct(owner, lifetime);
    }

    public EntityBubble(World world, OwnerIdentity owner, int lifetime, Entity captive) {
        this(world, owner, lifetime);
        if (captive.getClass() == EntityGhast.class) {
            visualWidth = GHAST_VISUAL_WIDTH;
            visualHeight = GHAST_VISUAL_HEIGHT;
            fixedVisualBounds = true;
            visualCenterOffset = GHAST_VISUAL_CENTER_OFFSET;
        } else {
            visualWidth = validSize(captive.width, DEFAULT_VISUAL_WIDTH);
            visualHeight = validSize(captive.height, DEFAULT_VISUAL_HEIGHT);
            if (TWILIGHT_NAGA_CLASS.equals(
                captive.getClass()
                    .getName())) {
                visualCenterOffset = TWILIGHT_NAGA_CENTER_CORRECTION;
            } else if (captive.getClass() == EntityPig.class) {
                visualCenterOffset = PIG_CENTER_CORRECTION;
            }
        }
    }

    /** Creates the damaging dark-orb variant used by Entrapment. */
    public EntityBubble(World world, OwnerIdentity owner, int lifetime, Entity captive, int damageInterval,
        float damageMultiplier) {
        this(world, owner, lifetime, captive);
        darkOrb = true;
        this.damageInterval = requireDamageInterval(damageInterval);
        this.damageMultiplier = requireDamageMultiplier(damageMultiplier);
        // Entrapment is always a fixed three-block billboard, so its fallback
        // centre follows the captive's hitbox rather than Bubble's model-size
        // corrections for creatures such as ghasts and nagas.
        visualWidth = validSize(captive.width, DEFAULT_VISUAL_WIDTH);
        visualHeight = validSize(captive.height, DEFAULT_VISUAL_HEIGHT);
        fixedVisualBounds = false;
        visualCenterOffset = 0;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (isDead) {
            return;
        }

        EntityLivingBase currentRider = riddenByEntity instanceof EntityLivingBase living ? living : null;
        if ((rememberedRider == null || rememberedRider.get() == null) && currentRider != null
            && !currentRider.isDead) {
            rememberedRider = new WeakReference<>(currentRider);
        }
        if (currentRider == null && rememberedRider != null) {
            EntityLivingBase remembered = rememberedRider.get();
            if (remembered != null && !remembered.isDead) {
                remembered.mountEntity(this);
                currentRider = remembered;
            }
        }
        if (!darkOrb && ticksExisted <= 1 && currentRider != null) {
            currentRider.hurtTime = 0;
        }

        moveEntity(0, ASCENT_PER_TICK, 0);

        if (darkOrb) {
            updateEntrapment(currentRider);
        }

        if (!worldObj.isRemote && currentRider == null && ticksExisted > 1) {
            if (darkOrb) {
                disappear();
            } else {
                pop();
            }
        }
    }

    private void updateEntrapment(EntityLivingBase currentRider) {
        if (worldObj.isRemote) {
            spawnEntrapmentParticles();
            return;
        }
        if (currentRider != null && isDamageTick(currentRider.ticksExisted, damageInterval)) {
            SpellDamage.attackIndirect(
                SpellIds.ENTRAPMENT,
                this,
                getOwnerIdentity(),
                currentRider,
                damageMultiplier,
                SpellDamageType.MAGIC);
        }

        if (getLifetime() - ticksExisted == ENTRAPMENT_VANISH_LEAD_TICKS) {
            playSound(ENTRAPMENT_VANISH_SOUND, 1.5F, 1);
            return;
        }
        if (ticksExisted % ENTRAPMENT_AMBIENT_INTERVAL_TICKS == 1 && ticksExisted < ENTRAPMENT_LAST_AMBIENT_TICK) {
            playSound(ENTRAPMENT_AMBIENT_SOUND, 1.5F, 1);
        }
    }

    private void spawnEntrapmentParticles() {
        for (int index = 0; index < ENTRAPMENT_PARTICLE_COUNT; index++) {
            worldObj.spawnParticle(
                "portal",
                posX + (rand.nextDouble() - 0.5) * width,
                posY + rand.nextDouble() * height + 0.5,
                posZ + (rand.nextDouble() - 0.5) * width,
                (rand.nextDouble() - 0.5) * 2,
                -rand.nextDouble(),
                (rand.nextDouble() - 0.5) * 2);
        }
    }

    @Override
    public double getMountedYOffset() {
        return 0.1;
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    public boolean isDarkOrb() {
        return darkOrb;
    }

    public int getDamageInterval() {
        return damageInterval;
    }

    public float getDamageMultiplier() {
        return damageMultiplier;
    }

    public boolean burstsWhenCaptiveIsAttacked() {
        return !darkOrb;
    }

    /** Current captive width, falling back to the dimensions synchronized at cast time. */
    public float getVisualWidth() {
        if (fixedVisualBounds) {
            return visualWidth;
        }
        Entity rider = riddenByEntity;
        if (rider != null && rider.boundingBox != null) {
            AxisAlignedBB bounds = rider.boundingBox;
            return validSize((float) Math.max(bounds.maxX - bounds.minX, bounds.maxZ - bounds.minZ), visualWidth);
        }
        return visualWidth;
    }

    /** Current captive height, falling back to the dimensions synchronized at cast time. */
    public float getVisualHeight() {
        if (fixedVisualBounds) {
            return visualHeight;
        }
        Entity rider = riddenByEntity;
        if (rider != null && rider.boundingBox != null) {
            AxisAlignedBB bounds = rider.boundingBox;
            return validSize((float) (bounds.maxY - bounds.minY), visualHeight);
        }
        return visualHeight;
    }

    /** Vertical center of the captive's live bounds relative to this construct. */
    public double getVisualCenterYOffset() {
        Entity rider = riddenByEntity;
        if (darkOrb) {
            return rider == null ? visualHeight / 2 : rider.height / 2;
        }
        if (fixedVisualBounds) {
            return (rider == null ? 0 : rider.posY - posY) + visualCenterOffset;
        }
        if (rider != null && rider.boundingBox != null) {
            AxisAlignedBB bounds = rider.boundingBox;
            double offset = (bounds.minY + bounds.maxY) / 2 - posY;
            if (Double.isFinite(offset)) {
                return offset + visualCenterOffset;
            }
        }
        return getMountedYOffset() + visualHeight / 2 + visualCenterOffset;
    }

    @Override
    public void despawn() {
        if (darkOrb) {
            disappear();
        } else {
            pop();
        }
    }

    public void pop() {
        if (isDead) {
            return;
        }
        if (darkOrb) {
            disappear();
            return;
        }
        if (worldObj != null && !worldObj.isRemote) {
            playSound(POP_SOUND, 1.5F, 1);
        }
        disappear();
    }

    private void disappear() {
        if (isDead) {
            return;
        }
        if (riddenByEntity != null) {
            riddenByEntity.mountEntity(null);
        }
        setDead();
    }

    @Override
    protected void writeConstructToNBT(NBTTagCompound compound) {
        compound.setBoolean(DARK_ORB_KEY, darkOrb);
        compound.setInteger(DAMAGE_INTERVAL_KEY, damageInterval);
        compound.setFloat(DAMAGE_MULTIPLIER_KEY, damageMultiplier);
        compound.setFloat(VISUAL_WIDTH_KEY, visualWidth);
        compound.setFloat(VISUAL_HEIGHT_KEY, visualHeight);
        compound.setBoolean(FIXED_VISUAL_BOUNDS_KEY, fixedVisualBounds);
        compound.setFloat(VISUAL_CENTER_OFFSET_KEY, visualCenterOffset);
    }

    @Override
    protected void readConstructFromNBT(NBTTagCompound compound) {
        darkOrb = compound.getBoolean(DARK_ORB_KEY);
        damageInterval = compound.hasKey(DAMAGE_INTERVAL_KEY)
            ? requireDamageInterval(compound.getInteger(DAMAGE_INTERVAL_KEY))
            : DEFAULT_DAMAGE_INTERVAL;
        damageMultiplier = compound.hasKey(DAMAGE_MULTIPLIER_KEY)
            ? requireDamageMultiplier(compound.getFloat(DAMAGE_MULTIPLIER_KEY))
            : DEFAULT_DAMAGE_MULTIPLIER;
        visualWidth = validSize(compound.getFloat(VISUAL_WIDTH_KEY), DEFAULT_VISUAL_WIDTH);
        visualHeight = validSize(compound.getFloat(VISUAL_HEIGHT_KEY), DEFAULT_VISUAL_HEIGHT);
        fixedVisualBounds = compound.getBoolean(FIXED_VISUAL_BOUNDS_KEY);
        visualCenterOffset = compound.getFloat(VISUAL_CENTER_OFFSET_KEY);
    }

    @Override
    protected void writeConstructSpawnData(ByteBuf buffer) {
        buffer.writeBoolean(darkOrb);
        buffer.writeInt(damageInterval);
        buffer.writeFloat(damageMultiplier);
        buffer.writeFloat(visualWidth);
        buffer.writeFloat(visualHeight);
        buffer.writeBoolean(fixedVisualBounds);
        buffer.writeFloat(visualCenterOffset);
    }

    @Override
    protected void readConstructSpawnData(ByteBuf buffer) {
        darkOrb = buffer.readBoolean();
        damageInterval = requireDamageInterval(buffer.readInt());
        damageMultiplier = requireDamageMultiplier(buffer.readFloat());
        visualWidth = validSize(buffer.readFloat(), DEFAULT_VISUAL_WIDTH);
        visualHeight = validSize(buffer.readFloat(), DEFAULT_VISUAL_HEIGHT);
        fixedVisualBounds = buffer.readBoolean();
        visualCenterOffset = buffer.readFloat();
    }

    private static float validSize(float value, float fallback) {
        return Float.isFinite(value) && value > 0 ? Math.min(value, MAX_VISUAL_SIZE) : fallback;
    }

    static boolean isDamageTick(int captiveAge, int interval) {
        return captiveAge >= 0 && captiveAge % requireDamageInterval(interval) == 0;
    }

    private static int requireDamageInterval(int value) {
        if (value <= 0) {
            throw new IllegalArgumentException("damageInterval must be positive");
        }
        return value;
    }

    private static float requireDamageMultiplier(float value) {
        if (!Float.isFinite(value) || value < 0) {
            throw new IllegalArgumentException("damageMultiplier must be a non-negative finite number");
        }
        return value;
    }
}
