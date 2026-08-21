package org.fentanylsolutions.uraltezauber.common.tile;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.block.ModBlocks;

/** Persistent mob payload and lifecycle for one segment of a petrified statue. */
public final class TileEntityPetrifiedStatue extends TileEntity {

    private static final int DATA_VERSION = 1;
    private static final int WEATHER_CHECK_INTERVAL = 200;
    private static final String PETRIFIED_TAG = "petrified";
    private static final Set<RemovalKey> ACTIVE_REMOVALS = new HashSet<>();

    private NBTTagCompound entityData;
    private float headYaw;
    private float bodyYaw;
    private float entityWidth = 1;
    private float entityHeight = 1;
    private int rootY;
    private int part;
    private int parts = 1;
    private long minimumReleaseAt;
    private long nextWeatherCheckAt;
    private boolean initialized;
    private transient EntityLiving displayEntity;
    private transient boolean displayEntityAttempted;

    public void initialize(NBTTagCompound capturedEntity, float capturedHeadYaw, float capturedBodyYaw,
        float capturedWidth, float capturedHeight, int capturedRootY, int capturedPart, int capturedParts,
        int minimumDurationTicks) {
        if (worldObj == null || capturedEntity == null
            || !capturedEntity.hasKey("id")
            || capturedPart < 0
            || capturedParts < 1
            || capturedParts > 3
            || capturedPart >= capturedParts
            || minimumDurationTicks <= 0) {
            throw new IllegalArgumentException("Invalid petrified statue state");
        }
        entityData = (NBTTagCompound) capturedEntity.copy();
        headYaw = capturedHeadYaw;
        bodyYaw = capturedBodyYaw;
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
        resetDisplayEntity();
        markDirty();
        if (!worldObj.isRemote) {
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    public boolean isInitialized() {
        return initialized;
    }

    public int getPart() {
        return part;
    }

    public float[] segmentBounds() {
        return segmentBounds(entityWidth, entityHeight, part, parts);
    }

    public EntityLiving getDisplayEntity() {
        if (!initialized || worldObj == null || displayEntityAttempted) {
            return displayEntity;
        }
        displayEntityAttempted = true;
        Entity entity = EntityList.createEntityFromNBT((NBTTagCompound) entityData.copy(), worldObj);
        if (!(entity instanceof EntityLiving living)) {
            UralteZauber.LOG
                .warn("Unable to reconstruct petrified entity {} for rendering", entityData.getString("id"));
            return null;
        }
        prepareEntity(living);
        displayEntity = living;
        return displayEntity;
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
            removeAllSegments();
            restoreCapturedEntity();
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
        if (part != 0 || now < minimumReleaseAt || now < nextWeatherCheckAt) {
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
    public AxisAlignedBB getRenderBoundingBox() {
        if (!initialized || part != 0) {
            return AxisAlignedBB.getBoundingBox(xCoord, yCoord, zCoord, xCoord + 1, yCoord + 1, zCoord + 1);
        }
        double halfWidth = Math.max(0.5, entityWidth / 2.0);
        return AxisAlignedBB.getBoundingBox(
            xCoord + 0.5 - halfWidth,
            rootY,
            zCoord + 0.5 - halfWidth,
            xCoord + 0.5 + halfWidth,
            rootY + Math.max(1, entityHeight),
            zCoord + 0.5 + halfWidth);
    }

    @Override
    public boolean shouldRenderInPass(int pass) {
        return pass == 0;
    }

    @Override
    public void writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        if (!initialized) {
            return;
        }
        compound.setInteger("v", DATA_VERSION);
        compound.setTag("entity", entityData.copy());
        compound.setFloat("headYaw", headYaw);
        compound.setFloat("bodyYaw", bodyYaw);
        compound.setFloat("entityWidth", entityWidth);
        compound.setFloat("entityHeight", entityHeight);
        compound.setInteger("rootY", rootY);
        compound.setInteger("part", part);
        compound.setInteger("parts", parts);
        compound.setLong("minimumReleaseAt", minimumReleaseAt);
        compound.setLong("nextWeatherCheckAt", nextWeatherCheckAt);
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        resetDisplayEntity();
        initialized = compound.getInteger("v") == DATA_VERSION && compound.hasKey("entity");
        if (!initialized) {
            clearState();
            return;
        }
        NBTTagCompound loadedEntity = compound.getCompoundTag("entity");
        int loadedPart = compound.getInteger("part");
        int loadedParts = compound.getInteger("parts");
        int loadedRootY = compound.getInteger("rootY");
        long loadedMinimumReleaseAt = compound.getLong("minimumReleaseAt");
        long loadedNextWeatherCheckAt = compound.getLong("nextWeatherCheckAt");
        if (!loadedEntity.hasKey("id") || loadedEntity.getString("id")
            .isEmpty()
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
        entityData = (NBTTagCompound) loadedEntity.copy();
        headYaw = compound.getFloat("headYaw");
        bodyYaw = compound.getFloat("bodyYaw");
        entityWidth = sanitizeDimension(compound.getFloat("entityWidth"));
        entityHeight = sanitizeDimension(compound.getFloat("entityHeight"));
        rootY = loadedRootY;
        part = loadedPart;
        parts = loadedParts;
        minimumReleaseAt = loadedMinimumReleaseAt;
        nextWeatherCheckAt = loadedNextWeatherCheckAt;
        initialized = true;
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound compound = new NBTTagCompound();
        writeToNBT(compound);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, compound);
    }

    @Override
    public void onDataPacket(NetworkManager network, S35PacketUpdateTileEntity packet) {
        readFromNBT(packet.func_148857_g());
        if (worldObj != null) {
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    static float[] segmentBounds(float width, float height, int part, int parts) {
        float safeWidth = sanitizeDimension(width);
        float safeHeight = sanitizeDimension(height);
        float halfWidth = safeWidth / 2;
        float minHorizontal = Math.max(0, 0.5F - halfWidth);
        float maxHorizontal = Math.min(1, 0.5F + halfWidth);
        float maximumY = part == parts - 1 ? Math.min(1, Math.max(0.0625F, safeHeight - part)) : 1;
        return new float[] { minHorizontal, 0, minHorizontal, maxHorizontal, maximumY, maxHorizontal };
    }

    static boolean shouldCrumble(int light, int randomRoll) {
        return light < randomRoll - 3;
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
                || statue.parts != parts) {
                return false;
            }
        }
        return true;
    }

    private void removeAllSegments() {
        for (int segment = parts - 1; segment >= 0; segment--) {
            int y = rootY + segment;
            if (worldObj.getBlock(xCoord, y, zCoord) == ModBlocks.PETRIFIED_STONE) {
                worldObj.func_147480_a(xCoord, y, zCoord, false);
            }
        }
    }

    private void restoreCapturedEntity() {
        Entity entity = EntityList.createEntityFromNBT((NBTTagCompound) entityData.copy(), worldObj);
        if (!(entity instanceof EntityLiving living)) {
            UralteZauber.LOG.error("Unable to restore petrified entity {}", entityData.getString("id"));
            return;
        }
        prepareEntity(living);
        living.getEntityData()
            .removeTag(PETRIFIED_TAG);
        if (!worldObj.spawnEntityInWorld(living)) {
            UralteZauber.LOG.error("World rejected restored petrified entity {}", entityData.getString("id"));
        }
    }

    private void prepareEntity(EntityLiving living) {
        living.isDead = false;
        living.setPosition(xCoord + 0.5, rootY, zCoord + 0.5);
        living.prevPosX = living.lastTickPosX = living.posX;
        living.prevPosY = living.lastTickPosY = living.posY;
        living.prevPosZ = living.lastTickPosZ = living.posZ;
        living.rotationYawHead = living.prevRotationYawHead = headYaw;
        living.renderYawOffset = living.prevRenderYawOffset = bodyYaw;
    }

    private void resetDisplayEntity() {
        displayEntity = null;
        displayEntityAttempted = false;
    }

    private void clearState() {
        initialized = false;
        entityData = null;
        headYaw = 0;
        bodyYaw = 0;
        entityWidth = 1;
        entityHeight = 1;
        rootY = 0;
        part = 0;
        parts = 1;
        minimumReleaseAt = 0;
        nextWeatherCheckAt = 0;
    }

    private static float sanitizeDimension(float value) {
        return Float.isFinite(value) && value > 0 ? value : 1;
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
