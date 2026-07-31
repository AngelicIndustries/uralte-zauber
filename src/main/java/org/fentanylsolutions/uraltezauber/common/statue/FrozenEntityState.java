package org.fentanylsolutions.uraltezauber.common.statue;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.common.casting.SpellCasting;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

import com.github.bsideup.jabel.Desugar;

/** Persistent, entity-local stasis used by Ice Statue. */
public final class FrozenEntityState {

    private static final int DATA_VERSION = 1;
    private static final String ROOT_TAG = "uraltezauber:ice_statue";
    private static final String VERSION_TAG = "v";
    private static final String EXPIRES_AT_TAG = "expiresAt";
    private static final String HITS_TAG = "hits";
    private static final String DIMENSION_TAG = "dimension";
    private static final String X_TAG = "x";
    private static final String Y_TAG = "y";
    private static final String Z_TAG = "z";
    private static final String YAW_TAG = "yaw";
    private static final String PITCH_TAG = "pitch";
    private static final String HEAD_YAW_TAG = "headYaw";
    private static final String BODY_YAW_TAG = "bodyYaw";
    private static final String ANIMATION_TICKS_TAG = "animationTicks";
    private static final String APPLIED_FROST_TAG = "appliedFrost";
    private static final String BOSS_FREEZE_TAG = "bossFreeze";
    private static final String NEXT_FEEDBACK_AT_TAG = "nextFeedbackAt";
    private static final int SEVERE_FROST_AMPLIFIER = 1;

    public static boolean freeze(EntityLivingBase entity, int lifetimeTicks) {
        if (entity == null || entity.worldObj == null
            || entity.worldObj.isRemote
            || !entity.isEntityAlive()
            || lifetimeTicks <= 0
            || isFrozen(entity)) {
            return false;
        }

        if (entity.ridingEntity != null) {
            entity.mountEntity(null);
        }
        entity.extinguish();
        entity.hurtTime = 0;
        NBTTagCompound state = new NBTTagCompound();
        state.setInteger(VERSION_TAG, DATA_VERSION);
        state.setLong(EXPIRES_AT_TAG, saturatedAdd(entity.worldObj.getTotalWorldTime(), lifetimeTicks));
        state.setInteger(HITS_TAG, Math.max(1, GameplayConfig.iceStatueThawHits));
        state.setInteger(DIMENSION_TAG, entity.worldObj.provider.dimensionId);
        state.setDouble(X_TAG, entity.posX);
        state.setDouble(Y_TAG, entity.posY);
        state.setDouble(Z_TAG, entity.posZ);
        state.setFloat(YAW_TAG, entity.rotationYaw);
        state.setFloat(PITCH_TAG, entity.rotationPitch);
        state.setFloat(HEAD_YAW_TAG, entity.rotationYawHead);
        state.setFloat(BODY_YAW_TAG, entity.renderYawOffset);
        state.setInteger(ANIMATION_TICKS_TAG, entity.ticksExisted);
        if (entity instanceof IBossDisplayData) {
            state.setBoolean(BOSS_FREEZE_TAG, true);
            state.setLong(
                NEXT_FEEDBACK_AT_TAG,
                saturatedAdd(entity.worldObj.getTotalWorldTime(), GameplayConfig.iceStatueBossFeedbackIntervalTicks));
        }
        captureAndApplySevereFrost(entity, state, lifetimeTicks);
        entity.getEntityData()
            .setTag(ROOT_TAG, state);
        lock(entity, state);
        if (entity instanceof EntityPlayerMP player) {
            SpellCasting.stopContinuousHeldItem(player);
            player.clearItemInUse();
        }
        UralteZauberNetwork.syncFrozenEntity(entity);
        return true;
    }

    public static boolean isFrozen(EntityLivingBase entity) {
        return validState(entity) != null;
    }

    public static NBTTagCompound validState(EntityLivingBase entity) {
        if (entity == null) {
            return null;
        }
        NBTTagCompound data = entity.getEntityData();
        if (!data.hasKey(ROOT_TAG)) {
            return null;
        }
        NBTTagCompound state = data.getCompoundTag(ROOT_TAG);
        if (state.getInteger(VERSION_TAG) != DATA_VERSION || state.getInteger(HITS_TAG) < 1) {
            data.removeTag(ROOT_TAG);
            return null;
        }
        return state;
    }

    public static boolean hasExpired(EntityLivingBase entity, NBTTagCompound state) {
        return entity.worldObj == null || entity.worldObj.provider.dimensionId != state.getInteger(DIMENSION_TAG)
            || entity.worldObj.getTotalWorldTime() >= state.getLong(EXPIRES_AT_TAG);
    }

    public static boolean isBossFreeze(NBTTagCompound state) {
        return state != null && state.getBoolean(BOSS_FREEZE_TAG);
    }

    public static void lock(EntityLivingBase entity, NBTTagCompound state) {
        double x = state.getDouble(X_TAG);
        double y = state.getDouble(Y_TAG);
        double z = state.getDouble(Z_TAG);
        float yaw = state.getFloat(YAW_TAG);
        float pitch = state.getFloat(PITCH_TAG);
        float headYaw = state.getFloat(HEAD_YAW_TAG);
        float bodyYaw = state.getFloat(BODY_YAW_TAG);
        if (!state.hasKey(ANIMATION_TICKS_TAG)) {
            state.setInteger(ANIMATION_TICKS_TAG, entity.ticksExisted);
        }
        entity.setPosition(x, y, z);
        entity.prevPosX = entity.lastTickPosX = x;
        entity.prevPosY = entity.lastTickPosY = y;
        entity.prevPosZ = entity.lastTickPosZ = z;
        entity.motionX = 0;
        entity.motionY = 0;
        entity.motionZ = 0;
        entity.fallDistance = 0;
        entity.moveForward = 0;
        entity.moveStrafing = 0;
        entity.rotationYaw = entity.prevRotationYaw = yaw;
        entity.rotationPitch = entity.prevRotationPitch = pitch;
        entity.rotationYawHead = entity.prevRotationYawHead = headYaw;
        entity.renderYawOffset = entity.prevRenderYawOffset = bodyYaw;
        entity.ticksExisted = state.getInteger(ANIMATION_TICKS_TAG);
        if (entity instanceof EntitySquid squid) {
            squid.prevSquidPitch = squid.squidPitch;
            squid.prevSquidYaw = squid.squidYaw;
            squid.prevSquidRotation = squid.squidRotation;
            squid.lastTentacleAngle = squid.tentacleAngle;
        }
        entity.setSprinting(false);
        fullyExtinguish(entity);
        MultipartEntitySupport.captureAndLockParts(entity);
        entity.velocityChanged = true;
    }

    /** Restores ordinary living-entity pushing while the frozen entity's own update is canceled. */
    public static void pushNearbyEntities(EntityLivingBase frozen) {
        if (frozen == null || frozen.worldObj == null || frozen.worldObj.isRemote) {
            return;
        }
        for (Object candidate : frozen.worldObj
            .getEntitiesWithinAABBExcludingEntity(frozen, frozen.boundingBox.expand(0.2, 0, 0.2))) {
            if (candidate instanceof Entity other && other.canBePushed()
                && (!(other instanceof EntityLivingBase living) || !isFrozen(living))) {
                other.applyEntityCollision(frozen);
            }
        }
    }

    public static void maintainFrozenEffects(EntityLivingBase entity, NBTTagCompound state) {
        fullyExtinguish(entity);
        if (entity.worldObj == null || entity.worldObj.isRemote) {
            return;
        }
        if (state.getBoolean(APPLIED_FROST_TAG)) {
            PotionEffect frost = entity.getActivePotionEffect(ModPotions.frost);
            if (frost == null || frost.getAmplifier() < SEVERE_FROST_AMPLIFIER) {
                long remaining = Math.max(1, state.getLong(EXPIRES_AT_TAG) - entity.worldObj.getTotalWorldTime());
                entity.addPotionEffect(
                    new PotionEffect(
                        ModPotions.frost.id,
                        (int) Math.min(Integer.MAX_VALUE, remaining),
                        SEVERE_FROST_AMPLIFIER));
            }
        }
        if (state.getBoolean(BOSS_FREEZE_TAG)) {
            long now = entity.worldObj.getTotalWorldTime();
            long expiresAt = state.getLong(EXPIRES_AT_TAG);
            long nextFeedback = state.getLong(NEXT_FEEDBACK_AT_TAG);
            int interval = Math.max(1, GameplayConfig.iceStatueBossFeedbackIntervalTicks);
            while (nextFeedback < expiresAt && now >= nextFeedback) {
                emitChipFeedback(entity, MultipartEntitySupport.randomEffectAnchor(entity));
                nextFeedback = saturatedAdd(nextFeedback, interval);
            }
            state.setLong(NEXT_FEEDBACK_AT_TAG, nextFeedback);
        }
    }

    /** Counts an entity-caused blow. Frozen targets take no damage. */
    public static void hit(EntityLivingBase entity) {
        hit(entity, entity);
    }

    /** Counts a blow landing on an owner or one of its multipart hitboxes. */
    public static void hit(EntityLivingBase entity, Entity impactTarget) {
        if (entity == null || entity.worldObj == null || entity.worldObj.isRemote) {
            return;
        }
        NBTTagCompound state = validState(entity);
        if (state == null) {
            return;
        }
        int remaining = state.getInteger(HITS_TAG) - 1;
        if (remaining <= 0) {
            thaw(entity, true);
            return;
        }
        state.setInteger(HITS_TAG, remaining);
        emitChipFeedback(entity, impactTarget == null ? entity : impactTarget);
        UralteZauberNetwork.syncFrozenEntity(entity);
    }

    private static void emitChipFeedback(EntityLivingBase owner, Entity anchor) {
        owner.worldObj.playSoundEffect(
            anchor.posX,
            anchor.posY + anchor.height * 0.5,
            anchor.posZ,
            "dig.glass",
            0.7F,
            1.4F + owner.worldObj.rand.nextFloat() * 0.25F);
        for (int index = 0; index < 2; index++) {
            UralteZauberNetwork.sendSpellEntityEffect(
                SpellIds.ICE_SHARD,
                owner,
                anchor.posX + (owner.worldObj.rand.nextDouble() - 0.5) * anchor.width * 0.65,
                anchor.posY + anchor.height * (0.3 + owner.worldObj.rand.nextDouble() * 0.4),
                anchor.posZ + (owner.worldObj.rand.nextDouble() - 0.5) * anchor.width * 0.65);
        }
    }

    public static void thaw(EntityLivingBase entity, boolean shattered) {
        if (entity == null || validState(entity) == null) {
            return;
        }
        MultipartEntitySupport.thawParts(entity);
        entity.getEntityData()
            .removeTag(ROOT_TAG);
        entity.velocityChanged = true;
        if (!entity.worldObj.isRemote) {
            UralteZauberNetwork.syncFrozenEntity(entity);
            if (shattered) {
                entity.worldObj.playSoundEffect(
                    entity.posX,
                    entity.posY + entity.height * 0.5,
                    entity.posZ,
                    "dig.glass",
                    1.5F,
                    0.9F + entity.worldObj.rand.nextFloat() * 0.2F);
                UralteZauberNetwork.sendSpellEntityEffect(SpellIds.ICE_STATUE, entity);
            }
        }
    }

    public static Snapshot snapshot(EntityLivingBase entity) {
        NBTTagCompound state = validState(entity);
        return state == null ? Snapshot.THAWED
            : new Snapshot(
                true,
                state.getLong(EXPIRES_AT_TAG),
                state.getInteger(HITS_TAG),
                state.getInteger(DIMENSION_TAG),
                state.getDouble(X_TAG),
                state.getDouble(Y_TAG),
                state.getDouble(Z_TAG),
                state.getFloat(YAW_TAG),
                state.getFloat(PITCH_TAG),
                state.getFloat(HEAD_YAW_TAG),
                state.getFloat(BODY_YAW_TAG));
    }

    public static void applyClient(EntityLivingBase entity, Snapshot snapshot) {
        if (snapshot == null || !snapshot.frozen()) {
            MultipartEntitySupport.thawParts(entity);
            entity.getEntityData()
                .removeTag(ROOT_TAG);
            return;
        }
        NBTTagCompound previousState = validState(entity);
        int animationTicks = previousState == null ? entity.ticksExisted
            : previousState.getInteger(ANIMATION_TICKS_TAG);
        NBTTagCompound state = new NBTTagCompound();
        state.setInteger(VERSION_TAG, DATA_VERSION);
        state.setLong(EXPIRES_AT_TAG, snapshot.expiresAt());
        state.setInteger(HITS_TAG, snapshot.hitsRemaining());
        state.setInteger(DIMENSION_TAG, snapshot.dimension());
        state.setDouble(X_TAG, snapshot.x());
        state.setDouble(Y_TAG, snapshot.y());
        state.setDouble(Z_TAG, snapshot.z());
        state.setFloat(YAW_TAG, snapshot.yaw());
        state.setFloat(PITCH_TAG, snapshot.pitch());
        state.setFloat(HEAD_YAW_TAG, snapshot.headYaw());
        state.setFloat(BODY_YAW_TAG, snapshot.bodyYaw());
        state.setInteger(ANIMATION_TICKS_TAG, animationTicks);
        entity.getEntityData()
            .setTag(ROOT_TAG, state);
        lock(entity, state);
    }

    private static long saturatedAdd(long value, int amount) {
        return value > Long.MAX_VALUE - amount ? Long.MAX_VALUE : value + amount;
    }

    private static void captureAndApplySevereFrost(EntityLivingBase entity, NBTTagCompound state, int lifetimeTicks) {
        if (entity instanceof EntityPlayer || SpellDamage.isImmune(SpellDamageType.FROST, entity)) {
            return;
        }
        state.setBoolean(APPLIED_FROST_TAG, true);
        PotionEffect previous = entity.getActivePotionEffect(ModPotions.frost);
        int amplifier = previous == null ? SEVERE_FROST_AMPLIFIER
            : Math.max(SEVERE_FROST_AMPLIFIER, previous.getAmplifier());
        int duration = previous == null ? lifetimeTicks : Math.max(lifetimeTicks, previous.getDuration());
        entity.addPotionEffect(new PotionEffect(ModPotions.frost.id, duration, amplifier));
    }

    private static void fullyExtinguish(EntityLivingBase entity) {
        entity.extinguish();
        byte flags = entity.getDataWatcher()
            .getWatchableObjectByte(0);
        if ((flags & 1) != 0) {
            entity.getDataWatcher()
                .updateObject(0, Byte.valueOf((byte) (flags & ~1)));
        }
    }

    @Desugar
    public record Snapshot(boolean frozen, long expiresAt, int hitsRemaining, int dimension, double x, double y,
        double z, float yaw, float pitch, float headYaw, float bodyYaw) {

        public static final Snapshot THAWED = new Snapshot(false, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
    }

    private FrozenEntityState() {}
}
