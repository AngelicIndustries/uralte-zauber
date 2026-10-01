package org.fentanylsolutions.uraltezauber.common.tile;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.block.ModBlocks;
import org.fentanylsolutions.uraltezauber.common.statue.FrozenEntityState;
import org.fentanylsolutions.uraltezauber.common.statue.StatuePose;

/** Legacy statue-block data retained solely to migrate old saves into live, entity-only statues. */
public final class TileEntityPetrifiedStatue extends TileEntity {

    private static final int DATA_VERSION = 2;
    private static final int LEGACY_DATA_VERSION = 1;
    private static final int WEATHER_CHECK_INTERVAL = 200;
    private static final String PETRIFIED_TAG = "petrified";
    private static final String POSE_TAG = "statuePose";
    private static final String ENTITY_UUID_MOST_TAG = "entityUuidMost";
    private static final String ENTITY_UUID_LEAST_TAG = "entityUuidLeast";
    private static final Set<RemovalKey> ACTIVE_REMOVALS = new HashSet<>();

    private UUID entityUuid;
    private NBTTagCompound legacyEntityData;
    private StatuePose capturedPose;
    private float entityWidth = 1;
    private float entityHeight = 1;
    private int rootY;
    private int part;
    private int parts = 1;
    private long minimumReleaseAt;
    private long nextWeatherCheckAt;
    private boolean initialized;
    private transient EntityLiving capturedEntity;

    public void initialize(UUID capturedEntityUuid, StatuePose pose, float capturedWidth, float capturedHeight,
        int capturedRootY, int capturedPart, int capturedParts, int minimumDurationTicks) {
        if (worldObj == null || capturedEntityUuid == null
            || pose == null
            || !pose.isFinite()
            || capturedPart < 0
            || capturedParts < 1
            || capturedParts > 3
            || capturedPart >= capturedParts
            || minimumDurationTicks <= 0) {
            throw new IllegalArgumentException("Invalid petrified statue state");
        }
        entityUuid = capturedEntityUuid;
        legacyEntityData = null;
        capturedPose = pose;
        entityWidth = sanitizeDimension(capturedWidth);
        entityHeight = sanitizeDimension(capturedHeight);
        rootY = capturedRootY;
        part = capturedPart;
        parts = capturedParts;
        long now = Math.max(0, worldObj.getTotalWorldTime());
        minimumReleaseAt = saturatedAdd(now, minimumDurationTicks);
        long firstCheckDelay = ((long) minimumDurationTicks / WEATHER_CHECK_INTERVAL + 1) * WEATHER_CHECK_INTERVAL;
        nextWeatherCheckAt = saturatedAdd(now, firstCheckDelay);
        initialized = true;
        capturedEntity = null;
        markDirty();
        if (!worldObj.isRemote) {
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    public boolean isInitialized() {
        return initialized;
    }

    /** Retires only this entity's old invisible column, without releasing or recreating the mob. */
    public void detachForEntity(net.minecraft.entity.EntityLivingBase entity) {
        if (!initialized || worldObj == null
            || worldObj.isRemote
            || !entity.getUniqueID()
                .equals(entityUuid)
            || !FrozenEntityState.isPetrifiedAt(entity, xCoord, rootY, zCoord)) return;
        RemovalKey key = new RemovalKey(worldObj, xCoord, rootY, zCoord);
        if (!ACTIVE_REMOVALS.add(key)) return;
        try {
            FrozenEntityState.detachStoneAnchor(entity, minimumReleaseAt, nextWeatherCheckAt);
            for (int segment = parts - 1; segment >= 0; segment--) {
                int y = rootY + segment;
                if (worldObj.getBlock(xCoord, y, zCoord) == ModBlocks.PETRIFIED_STONE
                    && worldObj.getTileEntity(xCoord, y, zCoord) instanceof TileEntityPetrifiedStatue tile
                    && entityUuid.equals(tile.entityUuid)
                    && tile.rootY == rootY) {
                    // Ordinary neighbor updates let surrounding water refill the vacated cells.
                    worldObj.setBlockToAir(xCoord, y, zCoord);
                }
            }
        } finally {
            ACTIVE_REMOVALS.remove(key);
        }
    }

    public int getPart() {
        return part;
    }

    public float[] segmentBounds() {
        return segmentBounds(entityWidth, entityHeight, getOffsetX(), getOffsetZ(), part, parts);
    }

    public double getOffsetX() {
        return capturedPose == null ? 0.5 : sanitizeOffset(capturedPose.x() - xCoord);
    }

    public double getOffsetZ() {
        return capturedPose == null ? 0.5 : sanitizeOffset(capturedPose.z() - zCoord);
    }

    public StatuePose getCapturedPose() {
        return capturedPose;
    }

    public UUID getCapturedEntityUuid() {
        return entityUuid;
    }

    public void releaseFromBrokenSegment() {
        if (!initialized || worldObj == null || worldObj.isRemote) {
            return;
        }
        RemovalKey key = new RemovalKey(worldObj, xCoord, rootY, zCoord);
        if (!ACTIVE_REMOVALS.add(key)) {
            return;
        }
        try {
            EntityLiving entity = findCapturedEntity();
            if (entity != null) {
                FrozenEntityState.releasePetrified(entity);
            } else if (legacyEntityData != null) {
                restoreLegacyEntity(false);
            }
            removeAllSegments();
        } finally {
            ACTIVE_REMOVALS.remove(key);
        }
    }

    @Override
    public void updateEntity() {
        if (worldObj == null || worldObj.isRemote) {
            return;
        }
        if (!initialized) {
            if (worldObj.getBlock(xCoord, yCoord, zCoord) == ModBlocks.PETRIFIED_STONE) {
                worldObj.setBlockToAir(xCoord, yCoord, zCoord);
            }
            return;
        }

        long now = Math.max(0, worldObj.getTotalWorldTime());
        if (now % 20 == part && !hasCompleteStructure()) {
            releaseFromBrokenSegment();
            return;
        }
        if (part != 0) {
            return;
        }
        EntityLiving liveEntity = findCapturedEntity();
        if (legacyEntityData != null) {
            if (liveEntity == null) {
                liveEntity = restoreLegacyEntity(true);
            } else {
                clearLegacyEntityFromSegments();
            }
        }
        if (liveEntity != null) {
            detachForEntity(liveEntity);
            return;
        }
        if (now < minimumReleaseAt || now < nextWeatherCheckAt) {
            return;
        }

        nextWeatherCheckAt = saturatedAdd(now, WEATHER_CHECK_INTERVAL);
        markDirty();
        int light = worldObj.getBlockLightValue(xCoord, yCoord, zCoord);
        if (shouldCrumble(light, worldObj.rand.nextInt(12))) {
            worldObj.func_147480_a(xCoord, yCoord, zCoord, false);
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        writeState(compound, true);
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        capturedEntity = null;
        int version = compound.getInteger("v");
        if (version == DATA_VERSION) {
            readCurrentState(compound);
        } else if (version == LEGACY_DATA_VERSION && compound.hasKey("entity", 10)) {
            readLegacyState(compound);
        } else {
            clearState();
        }
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound compound = new NBTTagCompound();
        super.writeToNBT(compound);
        writeState(compound, false);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, compound);
    }

    @Override
    public void onDataPacket(NetworkManager network, S35PacketUpdateTileEntity packet) {
        readFromNBT(packet.func_148857_g());
        if (worldObj != null) {
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    static float[] segmentBounds(float width, float height, double offsetX, double offsetZ, int part, int parts) {
        float safeWidth = sanitizeDimension(width);
        float safeHeight = sanitizeDimension(height);
        float halfWidth = safeWidth / 2;
        float centerX = (float) sanitizeOffset(offsetX);
        float centerZ = (float) sanitizeOffset(offsetZ);
        float minimumX = Math.max(0, centerX - halfWidth);
        float maximumX = Math.min(1, centerX + halfWidth);
        float minimumZ = Math.max(0, centerZ - halfWidth);
        float maximumZ = Math.min(1, centerZ + halfWidth);
        float maximumY = part == parts - 1 ? Math.min(1, Math.max(0.0625F, safeHeight - part)) : 1;
        return new float[] { minimumX, 0, minimumZ, maximumX, maximumY, maximumZ };
    }

    public static boolean shouldCrumble(int light, int randomRoll) {
        return light < randomRoll - 3;
    }

    void writeState(NBTTagCompound compound, boolean includeLegacyEntity) {
        if (!initialized) {
            return;
        }
        compound.setInteger("v", DATA_VERSION);
        compound.setLong(ENTITY_UUID_MOST_TAG, entityUuid.getMostSignificantBits());
        compound.setLong(ENTITY_UUID_LEAST_TAG, entityUuid.getLeastSignificantBits());
        capturedPose.writeTo(compound, POSE_TAG);
        compound.setFloat("entityWidth", entityWidth);
        compound.setFloat("entityHeight", entityHeight);
        compound.setInteger("rootY", rootY);
        compound.setInteger("part", part);
        compound.setInteger("parts", parts);
        compound.setLong("minimumReleaseAt", minimumReleaseAt);
        compound.setLong("nextWeatherCheckAt", nextWeatherCheckAt);
        if (includeLegacyEntity && legacyEntityData != null) {
            compound.setTag("legacyEntity", legacyEntityData.copy());
        }
    }

    private void readCurrentState(NBTTagCompound compound) {
        if (!compound.hasKey(ENTITY_UUID_MOST_TAG, 4) || !compound.hasKey(ENTITY_UUID_LEAST_TAG, 4)) {
            clearState();
            return;
        }
        UUID loadedUuid = new UUID(compound.getLong(ENTITY_UUID_MOST_TAG), compound.getLong(ENTITY_UUID_LEAST_TAG));
        NBTTagCompound loadedLegacy = compound.hasKey("legacyEntity", 10) ? compound.getCompoundTag("legacyEntity")
            : null;
        readValidatedState(compound, loadedUuid, loadedLegacy, StatuePose.readFrom(compound, POSE_TAG));
    }

    private void readLegacyState(NBTTagCompound compound) {
        NBTTagCompound loadedEntity = compound.getCompoundTag("entity");
        if (!loadedEntity.hasKey("id") || loadedEntity.getString("id")
            .isEmpty() || !loadedEntity.hasKey("UUIDMost", 4) || !loadedEntity.hasKey("UUIDLeast", 4)) {
            clearState();
            return;
        }
        UUID loadedUuid = new UUID(loadedEntity.getLong("UUIDMost"), loadedEntity.getLong("UUIDLeast"));
        int loadedRootY = compound.getInteger("rootY");
        StatuePose pose = StatuePose.readFrom(compound, POSE_TAG);
        if (pose == null) {
            pose = readLegacyPose(compound, loadedEntity, loadedRootY);
        }
        readValidatedState(compound, loadedUuid, (NBTTagCompound) loadedEntity.copy(), pose);
    }

    private void readValidatedState(NBTTagCompound compound, UUID loadedUuid, NBTTagCompound loadedLegacy,
        StatuePose loadedPose) {
        int loadedPart = compound.getInteger("part");
        int loadedParts = compound.getInteger("parts");
        int loadedRootY = compound.getInteger("rootY");
        long loadedMinimumReleaseAt = compound.getLong("minimumReleaseAt");
        long loadedNextWeatherCheckAt = compound.getLong("nextWeatherCheckAt");
        if (loadedUuid == null || loadedPose == null
            || !loadedPose.isFinite()
            || loadedParts < 1
            || loadedParts > 3
            || loadedPart < 0
            || loadedPart >= loadedParts
            || loadedRootY < 0
            || loadedMinimumReleaseAt < 0
            || loadedNextWeatherCheckAt < loadedMinimumReleaseAt) {
            clearState();
            return;
        }
        entityUuid = loadedUuid;
        legacyEntityData = loadedLegacy == null ? null : (NBTTagCompound) loadedLegacy.copy();
        capturedPose = loadedPose;
        entityWidth = sanitizeDimension(compound.getFloat("entityWidth"));
        entityHeight = sanitizeDimension(compound.getFloat("entityHeight"));
        rootY = loadedRootY;
        part = loadedPart;
        parts = loadedParts;
        minimumReleaseAt = loadedMinimumReleaseAt;
        nextWeatherCheckAt = loadedNextWeatherCheckAt;
        initialized = true;
    }

    private boolean hasCompleteStructure() {
        for (int segment = 0; segment < parts; segment++) {
            int y = rootY + segment;
            if (worldObj.getBlock(xCoord, y, zCoord) != ModBlocks.PETRIFIED_STONE) {
                return false;
            }
            TileEntity tile = worldObj.getTileEntity(xCoord, y, zCoord);
            if (!(tile instanceof TileEntityPetrifiedStatue statue) || !statue.initialized
                || statue.rootY != rootY
                || statue.part != segment
                || statue.parts != parts
                || !entityUuid.equals(statue.entityUuid)) {
                return false;
            }
        }
        return true;
    }

    private EntityLiving findCapturedEntity() {
        if (capturedEntity != null && !capturedEntity.isDead
            && entityUuid.equals(capturedEntity.getUniqueID())
            && FrozenEntityState.isPetrifiedAt(capturedEntity, xCoord, rootY, zCoord)) {
            return capturedEntity;
        }
        capturedEntity = null;
        for (Object candidate : worldObj.loadedEntityList) {
            if (candidate instanceof EntityLiving living && entityUuid.equals(living.getUniqueID())
                && FrozenEntityState.isPetrifiedAt(living, xCoord, rootY, zCoord)) {
                capturedEntity = living;
                break;
            }
        }
        return capturedEntity;
    }

    private EntityLiving restoreLegacyEntity(boolean keepPetrified) {
        Entity entity = EntityList.createEntityFromNBT((NBTTagCompound) legacyEntityData.copy(), worldObj);
        if (!(entity instanceof EntityLiving living)) {
            UralteZauber.LOG.error("Unable to migrate legacy petrified entity {}", legacyEntityData.getString("id"));
            return null;
        }
        living.isDead = false;
        capturedPose.applyTo(living);
        living.getEntityData()
            .removeTag(PETRIFIED_TAG);
        if (!worldObj.spawnEntityInWorld(living)) {
            UralteZauber.LOG.error("World rejected migrated petrified entity {}", legacyEntityData.getString("id"));
            return null;
        }
        if (keepPetrified && !FrozenEntityState.petrify(living, capturedPose, xCoord, rootY, zCoord, parts)) {
            living.setDead();
            return null;
        }
        entityUuid = living.getUniqueID();
        capturedEntity = keepPetrified ? living : null;
        clearLegacyEntityFromSegments();
        return living;
    }

    private void clearLegacyEntityFromSegments() {
        for (int segment = 0; segment < parts; segment++) {
            TileEntity tile = worldObj.getTileEntity(xCoord, rootY + segment, zCoord);
            if (tile instanceof TileEntityPetrifiedStatue statue) {
                statue.entityUuid = entityUuid;
                statue.legacyEntityData = null;
                statue.capturedEntity = capturedEntity;
                statue.markDirty();
                worldObj.markBlockForUpdate(statue.xCoord, statue.yCoord, statue.zCoord);
            }
        }
    }

    private void removeAllSegments() {
        for (int segment = parts - 1; segment >= 0; segment--) {
            int y = rootY + segment;
            if (worldObj.getBlock(xCoord, y, zCoord) == ModBlocks.PETRIFIED_STONE) {
                worldObj.func_147480_a(xCoord, y, zCoord, false);
            }
        }
    }

    private void clearState() {
        initialized = false;
        entityUuid = null;
        legacyEntityData = null;
        capturedPose = null;
        entityWidth = 1;
        entityHeight = 1;
        rootY = 0;
        part = 0;
        parts = 1;
        minimumReleaseAt = 0;
        nextWeatherCheckAt = 0;
        capturedEntity = null;
    }

    private StatuePose readLegacyPose(NBTTagCompound statueData, NBTTagCompound capturedEntity, int capturedRootY) {
        double fallbackX = xCoord
            + (statueData.hasKey("offsetX") ? sanitizeOffset(statueData.getDouble("offsetX")) : 0.5);
        double fallbackZ = zCoord
            + (statueData.hasKey("offsetZ") ? sanitizeOffset(statueData.getDouble("offsetZ")) : 0.5);
        double x = fallbackX;
        double y = capturedRootY;
        double z = fallbackZ;
        NBTTagList position = capturedEntity.getTagList("Pos", 6);
        if (position.tagCount() >= 3) {
            x = finiteOr(position.func_150309_d(0), fallbackX);
            y = finiteOr(position.func_150309_d(1), capturedRootY);
            z = finiteOr(position.func_150309_d(2), fallbackZ);
        }
        float yaw = 0;
        float pitch = 0;
        NBTTagList rotation = capturedEntity.getTagList("Rotation", 5);
        if (rotation.tagCount() >= 2) {
            yaw = finiteOr(rotation.func_150308_e(0), 0);
            pitch = finiteOr(rotation.func_150308_e(1), 0);
        }
        return new StatuePose(
            x,
            y,
            z,
            yaw,
            pitch,
            finiteOr(statueData.getFloat("headYaw"), yaw),
            finiteOr(statueData.getFloat("bodyYaw"), yaw));
    }

    private static float sanitizeDimension(float value) {
        return Float.isFinite(value) && value > 0 ? value : 1;
    }

    private static double sanitizeOffset(double value) {
        return Double.isFinite(value) ? Math.max(0, Math.min(1, value)) : 0.5;
    }

    private static double finiteOr(double value, double fallback) {
        return Double.isFinite(value) ? value : fallback;
    }

    private static float finiteOr(float value, float fallback) {
        return Float.isFinite(value) ? value : fallback;
    }

    private static long saturatedAdd(long left, long right) {
        return left > Long.MAX_VALUE - right ? Long.MAX_VALUE : left + right;
    }

    private static final class RemovalKey {

        private final Object world;
        private final int x;
        private final int y;
        private final int z;

        private RemovalKey(Object world, int x, int y, int z) {
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof RemovalKey key && key.world == world && key.x == x && key.y == y && key.z == z;
        }

        @Override
        public int hashCode() {
            int result = System.identityHashCode(world);
            result = 31 * result + x;
            result = 31 * result + y;
            return 31 * result + z;
        }
    }
}
