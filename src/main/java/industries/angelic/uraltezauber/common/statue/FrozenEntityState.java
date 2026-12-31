package industries.angelic.uraltezauber.common.statue;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;

import com.github.bsideup.jabel.Desugar;

import industries.angelic.uraltezauber.api.damage.SpellDamageType;
import industries.angelic.uraltezauber.common.casting.SpellCasting;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.effect.ModPotions;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.common.tile.TileEntityPetrifiedStatue;
import industries.angelic.uraltezauber.config.GameplayConfig;

/** Persistent live-entity stasis shared by Ice Statue and Petrify. */
public final class FrozenEntityState {

    private static final int DATA_VERSION = 2;
    private static final int LEGACY_ICE_DATA_VERSION = 1;
    private static final String ROOT_TAG = "uraltezauber:statue_stasis";
    private static final String LEGACY_ICE_ROOT_TAG = "uraltezauber:ice_statue";
    private static final String VERSION_TAG = "v";
    private static final String MATERIAL_TAG = "material";
    private static final String EXPIRES_AT_TAG = "expiresAt";
    private static final String HITS_TAG = "hits";
    private static final String DIMENSION_TAG = "dimension";
    private static final String ANIMATION_TICKS_TAG = "animationTicks";
    private static final String APPLIED_FROST_TAG = "appliedFrost";
    private static final String BOSS_FREEZE_TAG = "bossFreeze";
    private static final String NEXT_FEEDBACK_AT_TAG = "nextFeedbackAt";
    private static final String ANCHOR_X_TAG = "anchorX";
    private static final String ANCHOR_Y_TAG = "anchorY";
    private static final String ANCHOR_Z_TAG = "anchorZ";
    private static final String ANCHOR_PARTS_TAG = "anchorParts";
    private static final int SEVERE_FROST_AMPLIFIER = 1;
    private static final int STONE_BREAK_HITS = 5;
    private static final String ENTITY_ONLY_TAG = "entityOnly";

    public static boolean freeze(EntityLivingBase entity, int lifetimeTicks) {
        if (!canEnterStasis(entity) || lifetimeTicks <= 0) {
            return false;
        }

        FrozenEntityDiagnostics.logState("SERVER_FREEZE_BEFORE", entity, Snapshot.THAWED);
        NBTTagCompound state = createState(entity, StatueMaterial.ICE, StatuePose.capture(entity));
        state.setLong(EXPIRES_AT_TAG, saturatedAdd(entity.worldObj.getTotalWorldTime(), lifetimeTicks));
        state.setInteger(HITS_TAG, Math.max(1, GameplayConfig.iceStatueThawHits));
        if (entity instanceof IBossDisplayData) {
            state.setBoolean(BOSS_FREEZE_TAG, true);
            state.setLong(
                NEXT_FEEDBACK_AT_TAG,
                saturatedAdd(entity.worldObj.getTotalWorldTime(), GameplayConfig.iceStatueBossFeedbackIntervalTicks));
        }
        captureAndApplySevereFrost(entity, state, lifetimeTicks);
        enterStasis(entity, state);
        FrozenEntityDiagnostics.logState("SERVER_FREEZE_LOCKED", entity, snapshot(entity));
        return true;
    }

    public static boolean petrify(EntityLivingBase entity, StatuePose pose, int minimumDurationTicks) {
        if (!canEnterStasis(entity) || pose == null || !pose.isFinite() || minimumDurationTicks <= 0) return false;
        NBTTagCompound state = createState(entity, StatueMaterial.STONE, pose);
        long now = entity.worldObj.getTotalWorldTime();
        configureEntityStone(
            state,
            saturatedAdd(now, minimumDurationTicks),
            saturatedAdd(now, (long) (minimumDurationTicks / 200 + 1) * 200));
        enterStasis(entity, state);
        return true;
    }

    /** Legacy block-statue loading only. New casts never create or depend on blocks. */
    public static boolean petrify(EntityLivingBase entity, StatuePose pose, int anchorX, int anchorY, int anchorZ,
        int anchorParts) {
        if (!canEnterStasis(entity) || pose == null || !pose.isFinite() || anchorParts < 1 || anchorParts > 3) {
            return false;
        }

        NBTTagCompound state = createState(entity, StatueMaterial.STONE, pose);
        state.setInteger(ANCHOR_X_TAG, anchorX);
        state.setInteger(ANCHOR_Y_TAG, anchorY);
        state.setInteger(ANCHOR_Z_TAG, anchorZ);
        state.setInteger(ANCHOR_PARTS_TAG, anchorParts);
        enterStasis(entity, state);
        FrozenEntityDiagnostics.logState("SERVER_PETRIFY_LOCKED", entity, snapshot(entity));
        return true;
    }

    public static boolean isFrozen(EntityLivingBase entity) {
        return material(entity) != StatueMaterial.NONE;
    }

    public static boolean isIceStatue(EntityLivingBase entity) {
        return material(entity) == StatueMaterial.ICE;
    }

    public static boolean isPetrified(EntityLivingBase entity) {
        return material(entity) == StatueMaterial.STONE;
    }

    public static StatueMaterial material(EntityLivingBase entity) {
        return material(validState(entity));
    }

    public static boolean isPetrifiedAt(EntityLivingBase entity, int anchorX, int anchorY, int anchorZ) {
        NBTTagCompound state = validState(entity);
        return material(state) == StatueMaterial.STONE && state.getInteger(ANCHOR_PARTS_TAG) > 0
            && state.getInteger(ANCHOR_X_TAG) == anchorX
            && state.getInteger(ANCHOR_Y_TAG) == anchorY
            && state.getInteger(ANCHOR_Z_TAG) == anchorZ;
    }

    /** Supplies hard collision while a preserved entity or one of its multipart hitboxes is in statue stasis. */
    public static AxisAlignedBB solidCollisionBox(Entity entity) {
        if (entity instanceof EntityLivingBase living && isFrozen(living)) {
            return entity.boundingBox;
        }
        return MultipartEntitySupport.isCapturedFrozenPart(entity) ? entity.boundingBox : null;
    }

    public static NBTTagCompound validState(EntityLivingBase entity) {
        if (entity == null) {
            return null;
        }
        NBTTagCompound data = entity.getEntityData();
        migrateLegacyIceState(data);
        if (!data.hasKey(ROOT_TAG, 10)) {
            return null;
        }
        NBTTagCompound state = data.getCompoundTag(ROOT_TAG);
        StatueMaterial material = material(state);
        boolean valid = state.getInteger(VERSION_TAG) == DATA_VERSION && material != StatueMaterial.NONE
            && StatuePose.readFrom(state)
                .isFinite();
        if (material == StatueMaterial.ICE) {
            valid &= state.getLong(EXPIRES_AT_TAG) > 0 && state.getInteger(HITS_TAG) > 0;
        } else if (material == StatueMaterial.STONE) {
            int parts = state.getInteger(ANCHOR_PARTS_TAG);
            valid &= state.getBoolean(ENTITY_ONLY_TAG) || parts >= 1 && parts <= 3;
        }
        if (!valid) {
            data.removeTag(ROOT_TAG);
            return null;
        }
        return state;
    }

    public static boolean hasExpired(EntityLivingBase entity, NBTTagCompound state) {
        if (entity.worldObj == null || entity.worldObj.provider.dimensionId != state.getInteger(DIMENSION_TAG)) {
            return true;
        }
        return material(state) == StatueMaterial.ICE
            && entity.worldObj.getTotalWorldTime() >= state.getLong(EXPIRES_AT_TAG);
    }

    public static boolean isBossFreeze(NBTTagCompound state) {
        return material(state) == StatueMaterial.ICE && state.getBoolean(BOSS_FREEZE_TAG);
    }

    public static void lock(EntityLivingBase entity, NBTTagCompound state) {
        if (!state.hasKey(ANIMATION_TICKS_TAG)) {
            state.setInteger(ANIMATION_TICKS_TAG, entity.ticksExisted);
        }
        StatuePose.readFrom(state)
            .applyTo(entity);
        if (state.hasKey("driftPreviousY") && (!entity.worldObj.isRemote
            || entity.worldObj.getTotalWorldTime() <= state.getLong("driftReceivedAt") + 1)) {
            entity.prevPosY = entity.lastTickPosY = state.getDouble("driftPreviousY");
        }
        entity.ticksExisted = state.getInteger(ANIMATION_TICKS_TAG);
        if (entity instanceof EntityPlayer player && player.worldObj.isRemote) {
            // A health packet can restart hurtTime after the statue packet. Stasis skips the countdown,
            // so vanilla would replay the same partial tick of damage roll and view bob every frame.
            player.hurtTime = 0;
            player.prevCameraYaw = player.cameraYaw = 0;
            player.prevCameraPitch = player.cameraPitch = 0;
        }
        if (entity instanceof EntityChicken chicken) {
            // AI ticks are stopped, but RenderChicken otherwise replays the last wing stroke every partial-tick cycle.
            chicken.field_70888_h = chicken.field_70886_e;
            chicken.field_70884_g = chicken.destPos;
        }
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

    public static void maintainFrozenEffects(EntityLivingBase entity, NBTTagCompound state) {
        fullyExtinguish(entity);
        if (entity.worldObj == null || entity.worldObj.isRemote) {
            return;
        }
        if (material(state) == StatueMaterial.STONE) {
            if (!state.getBoolean(ENTITY_ONLY_TAG)) {
                int x = state.getInteger(ANCHOR_X_TAG), y = state.getInteger(ANCHOR_Y_TAG),
                    z = state.getInteger(ANCHOR_Z_TAG);
                if (entity.worldObj.getTileEntity(x, y, z) instanceof TileEntityPetrifiedStatue tile) {
                    tile.detachForEntity(entity);
                } else {
                    thaw(entity, false);
                }
                return;
            }
            long now = entity.worldObj.getTotalWorldTime();
            if (now >= state.getLong("minimumReleaseAt") && now >= state.getLong("nextWeatherCheckAt")) {
                state.setLong("nextWeatherCheckAt", saturatedAdd(now, 200));
                int light = entity.worldObj.getBlockLightValue(
                    net.minecraft.util.MathHelper.floor_double(entity.posX),
                    net.minecraft.util.MathHelper.floor_double(entity.posY),
                    net.minecraft.util.MathHelper.floor_double(entity.posZ));
                if (TileEntityPetrifiedStatue.shouldCrumble(light, entity.worldObj.rand.nextInt(12)))
                    thaw(entity, true);
            }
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

    public static void detachStoneAnchor(EntityLivingBase entity, long minimumReleaseAt, long nextWeatherCheckAt) {
        NBTTagCompound state = validState(entity);
        if (material(state) != StatueMaterial.STONE) return;
        configureEntityStone(state, minimumReleaseAt, nextWeatherCheckAt);
        if (entity.worldObj != null && !entity.worldObj.isRemote) UralteZauberNetwork.syncFrozenEntity(entity);
    }

    private static void configureEntityStone(NBTTagCompound state, long minimumReleaseAt, long nextWeatherCheckAt) {
        state.setBoolean(ENTITY_ONLY_TAG, true);
        state.setInteger(HITS_TAG, STONE_BREAK_HITS);
        state.setLong("minimumReleaseAt", minimumReleaseAt);
        state.setLong("nextWeatherCheckAt", nextWeatherCheckAt);
        state.removeTag(ANCHOR_X_TAG);
        state.removeTag(ANCHOR_Y_TAG);
        state.removeTag(ANCHOR_Z_TAG);
        state.removeTag(ANCHOR_PARTS_TAG);
    }

    /** Counts an entity-caused blow against a statue. The preserved mob remains invulnerable. */
    public static void hit(EntityLivingBase entity) {
        hit(entity, entity);
    }

    /** Counts a blow landing on a statue owner or one of its multipart hitboxes. */
    public static void hit(EntityLivingBase entity, Entity impactTarget) {
        if (entity == null || entity.worldObj == null || entity.worldObj.isRemote) {
            return;
        }
        NBTTagCompound state = validState(entity);
        if (state == null) {
            return;
        }
        if (material(state) == StatueMaterial.STONE && !state.getBoolean(ENTITY_ONLY_TAG)) return;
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
        if (isPetrified(owner)) {
            owner.worldObj.playSoundEffect(anchor.posX, anchor.posY, anchor.posZ, "dig.stone", .7F, 1);
            return;
        }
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

    /** Puts off the earliest a petrified creature may crumble free to {@code ticks} from now, if that is later. */
    public static void holdPetrified(EntityLivingBase entity, int ticks) {
        NBTTagCompound state = validState(entity);
        if (state == null || !isPetrified(entity) || entity.worldObj == null) return;
        long until = saturatedAdd(entity.worldObj.getTotalWorldTime(), ticks);
        if (state.getLong("minimumReleaseAt") < until) state.setLong("minimumReleaseAt", until);
    }

    public static boolean releasePetrified(EntityLivingBase entity) {
        if (!isPetrified(entity)) {
            return false;
        }
        thaw(entity, false);
        return true;
    }

    public static void thaw(EntityLivingBase entity, boolean shattered) {
        NBTTagCompound state = validState(entity);
        if (entity == null || state == null) {
            return;
        }
        StatueMaterial releasedMaterial = material(state);
        FrozenEntityDiagnostics.logState("SERVER_THAW_BEFORE", entity, snapshot(entity));
        MultipartEntitySupport.thawParts(entity);
        clearState(entity);
        StatuePose.clearPendingInterpolation(entity);
        FrozenEntityDiagnostics.logState("SERVER_THAW_RELEASED", entity, Snapshot.THAWED);
        entity.velocityChanged = true;
        if (entity.worldObj != null && !entity.worldObj.isRemote) {
            UralteZauberNetwork.syncFrozenEntity(entity);
            if (shattered && releasedMaterial == StatueMaterial.ICE) {
                entity.worldObj.playSoundEffect(
                    entity.posX,
                    entity.posY + entity.height * 0.5,
                    entity.posZ,
                    "dig.glass",
                    1.5F,
                    0.9F + entity.worldObj.rand.nextFloat() * 0.2F);
                UralteZauberNetwork.sendSpellEntityEffect(SpellIds.ICE_STATUE, entity);
            } else if (shattered && releasedMaterial == StatueMaterial.STONE) {
                entity.worldObj.playAuxSFX(
                    2001,
                    net.minecraft.util.MathHelper.floor_double(entity.posX),
                    net.minecraft.util.MathHelper.floor_double(entity.posY + entity.height * .5),
                    net.minecraft.util.MathHelper.floor_double(entity.posZ),
                    net.minecraft.block.Block.getIdFromBlock(net.minecraft.init.Blocks.stone));
            }
        }
    }

    public static Snapshot snapshot(EntityLivingBase entity) {
        NBTTagCompound state = validState(entity);
        return state == null ? Snapshot.THAWED
            : new Snapshot(
                material(state),
                state.getLong(EXPIRES_AT_TAG),
                state.getInteger(HITS_TAG),
                state.getInteger(DIMENSION_TAG),
                StatuePose.readFrom(state));
    }

    public static void applyClient(EntityLivingBase entity, Snapshot snapshot) {
        if (snapshot == null || !snapshot.frozen()) {
            FrozenEntityDiagnostics.logState("CLIENT_THAW_PACKET_BEFORE", entity, FrozenEntityState.snapshot(entity));
            MultipartEntitySupport.thawParts(entity);
            clearState(entity);
            StatuePose.clearPendingInterpolation(entity);
            FrozenEntityDiagnostics.logState("CLIENT_THAW_PACKET_APPLIED", entity, Snapshot.THAWED);
            return;
        }
        FrozenEntityDiagnostics.logState("CLIENT_FREEZE_PACKET_BEFORE", entity, snapshot);
        NBTTagCompound previousState = validState(entity);
        double previousY = entity.posY;
        int animationTicks = previousState == null ? entity.ticksExisted
            : previousState.getInteger(ANIMATION_TICKS_TAG);
        NBTTagCompound state = new NBTTagCompound();
        state.setInteger(VERSION_TAG, DATA_VERSION);
        state.setInteger(
            MATERIAL_TAG,
            snapshot.material()
                .networkId());
        state.setLong(EXPIRES_AT_TAG, snapshot.expiresAt());
        state.setInteger(HITS_TAG, snapshot.hitsRemaining());
        state.setInteger(DIMENSION_TAG, snapshot.dimension());
        if (snapshot.material() == StatueMaterial.STONE) {
            state.setBoolean(ENTITY_ONLY_TAG, true);
        }
        snapshot.pose()
            .writeTo(state);
        state.setInteger(ANIMATION_TICKS_TAG, animationTicks);
        // Also interpolate airborne statues: vanilla terminal velocity approaches four blocks per tick.
        if (previousState != null && entity.worldObj != null && Math.abs(snapshot.y() - previousY) < 4.5) {
            state.setDouble("driftPreviousY", previousY);
            state.setLong("driftReceivedAt", entity.worldObj.getTotalWorldTime());
        }
        clearState(entity);
        entity.getEntityData()
            .setTag(ROOT_TAG, state);
        lock(entity, state);
        FrozenEntityDiagnostics.logState("CLIENT_FREEZE_PACKET_APPLIED", entity, snapshot(entity));
    }

    private static boolean canEnterStasis(EntityLivingBase entity) {
        return entity != null && entity.worldObj != null
            && !entity.worldObj.isRemote
            && entity.isEntityAlive()
            && !isFrozen(entity);
    }

    private static NBTTagCompound createState(EntityLivingBase entity, StatueMaterial material, StatuePose pose) {
        entity.extinguish();
        entity.hurtTime = 0;
        NBTTagCompound state = new NBTTagCompound();
        state.setInteger(VERSION_TAG, DATA_VERSION);
        state.setInteger(MATERIAL_TAG, material.networkId());
        state.setInteger(DIMENSION_TAG, entity.worldObj.provider.dimensionId);
        pose.writeTo(state);
        state.setInteger(ANIMATION_TICKS_TAG, entity.ticksExisted);
        state.setDouble("floatVelocity", Math.min(0, entity.motionY));
        state.setFloat("statueFallDistance", entity.fallDistance);
        return state;
    }

    private static void enterStasis(EntityLivingBase entity, NBTTagCompound state) {
        if (entity.riddenByEntity != null) {
            entity.riddenByEntity.mountEntity(null);
        }
        if (entity.ridingEntity != null) {
            entity.mountEntity(null);
        }
        clearState(entity);
        entity.getEntityData()
            .setTag(ROOT_TAG, state);
        lock(entity, state);
        if (entity instanceof EntityPlayerMP player) {
            SpellCasting.stopContinuousHeldItem(player);
            player.clearItemInUse();
        }
        UralteZauberNetwork.syncFrozenEntity(entity);
    }

    private static StatueMaterial material(NBTTagCompound state) {
        return state == null ? StatueMaterial.NONE : StatueMaterial.fromNetworkId(state.getInteger(MATERIAL_TAG));
    }

    private static void migrateLegacyIceState(NBTTagCompound data) {
        if (data.hasKey(ROOT_TAG, 10) || !data.hasKey(LEGACY_ICE_ROOT_TAG, 10)) {
            return;
        }
        NBTTagCompound legacy = data.getCompoundTag(LEGACY_ICE_ROOT_TAG);
        data.removeTag(LEGACY_ICE_ROOT_TAG);
        if (legacy.getInteger(VERSION_TAG) != LEGACY_ICE_DATA_VERSION || legacy.getInteger(HITS_TAG) < 1) {
            return;
        }
        NBTTagCompound migrated = (NBTTagCompound) legacy.copy();
        migrated.setInteger(VERSION_TAG, DATA_VERSION);
        migrated.setInteger(MATERIAL_TAG, StatueMaterial.ICE.networkId());
        data.setTag(ROOT_TAG, migrated);
    }

    private static void clearState(EntityLivingBase entity) {
        entity.getEntityData()
            .removeTag(ROOT_TAG);
        entity.getEntityData()
            .removeTag(LEGACY_ICE_ROOT_TAG);
    }

    private static long saturatedAdd(long value, long amount) {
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
    public record Snapshot(StatueMaterial material, long expiresAt, int hitsRemaining, int dimension, StatuePose pose) {

        public static final Snapshot THAWED = new Snapshot(StatueMaterial.NONE, 0, 0, 0, StatuePose.ORIGIN);

        public Snapshot(boolean frozen, long expiresAt, int hitsRemaining, int dimension, StatuePose pose) {
            this(frozen ? StatueMaterial.ICE : StatueMaterial.NONE, expiresAt, hitsRemaining, dimension, pose);
        }

        public Snapshot(boolean frozen, long expiresAt, int hitsRemaining, int dimension, double x, double y, double z,
            float yaw, float pitch, float headYaw, float bodyYaw) {
            this(frozen, expiresAt, hitsRemaining, dimension, new StatuePose(x, y, z, yaw, pitch, headYaw, bodyYaw));
        }

        public Snapshot(StatueMaterial material, long expiresAt, int hitsRemaining, int dimension, double x, double y,
            double z, float yaw, float pitch, float headYaw, float bodyYaw) {
            this(material, expiresAt, hitsRemaining, dimension, new StatuePose(x, y, z, yaw, pitch, headYaw, bodyYaw));
        }

        public boolean frozen() {
            return material != StatueMaterial.NONE;
        }

        public double x() {
            return pose.x();
        }

        public double y() {
            return pose.y();
        }

        public double z() {
            return pose.z();
        }

        public float yaw() {
            return pose.yaw();
        }

        public float pitch() {
            return pose.pitch();
        }

        public float headYaw() {
            return pose.headYaw();
        }

        public float bodyYaw() {
            return pose.bodyYaw();
        }
    }

    private FrozenEntityState() {}
}
