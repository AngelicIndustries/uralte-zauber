package org.fentanylsolutions.uraltezauber.common.statue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.UralteZauber;

/** Focused debug-mode traces for statue feet, render coordinates, and yaw interpolation. */
public final class FrozenEntityDiagnostics {

    private static final Map<EntityLivingBase, Long> LAST_NORMAL_CREEPER_LOG = Collections
        .synchronizedMap(new WeakHashMap<>());
    private static final Map<EntityLivingBase, Long> LOGGED_FROZEN_RENDER = Collections
        .synchronizedMap(new WeakHashMap<>());

    public static void logNormalCreeperRender(EntityLivingBase entity, double renderX, double renderY, double renderZ,
        float entityYaw, float partialTicks) {
        if (!UralteZauber.isDebugMode() || !(entity instanceof EntityCreeper)
            || entity.worldObj == null
            || !entity.worldObj.isRemote) {
            return;
        }
        long now = entity.worldObj.getTotalWorldTime();
        Long previous = LAST_NORMAL_CREEPER_LOG.get(entity);
        if (previous != null && now >= previous && now - previous < 20) {
            return;
        }
        LAST_NORMAL_CREEPER_LOG.put(entity, now);
        logState(
            "NORMAL_CREEPER_RENDER",
            entity,
            FrozenEntityState.snapshot(entity),
            renderX,
            renderY,
            renderZ,
            entityYaw,
            partialTicks);
    }

    public static void logFirstFrozenRender(EntityLivingBase entity, double renderX, double renderY, double renderZ) {
        if (!UralteZauber.isDebugMode() || entity == null || entity.worldObj == null) {
            return;
        }
        FrozenEntityState.Snapshot snapshot = FrozenEntityState.snapshot(entity);
        if (!snapshot.frozen()) {
            return;
        }
        Long previous = LOGGED_FROZEN_RENDER.put(entity, snapshot.expiresAt());
        if (previous != null && previous.longValue() == snapshot.expiresAt()) {
            return;
        }
        logState("CLIENT_FIRST_FROZEN_RENDER", entity, snapshot, renderX, renderY, renderZ, Float.NaN, 0);
    }

    public static void logPostThawRender(EntityLivingBase entity, double renderX, double renderY, double renderZ,
        float entityYaw, float partialTicks) {
        logState(
            "CLIENT_POST_THAW_RENDER",
            entity,
            FrozenEntityState.snapshot(entity),
            renderX,
            renderY,
            renderZ,
            entityYaw,
            partialTicks);
    }

    public static void logState(String stage, EntityLivingBase entity, FrozenEntityState.Snapshot snapshot) {
        logState(stage, entity, snapshot, Double.NaN, Double.NaN, Double.NaN, Float.NaN, Float.NaN);
    }

    public static void logClearedInterpolation(EntityLivingBase entity, FrozenEntityInterpolationAccess access) {
        if (!UralteZauber.isDebugMode() || access == null || access.uraltezauber$getPendingInterpolationSteps() <= 0) {
            return;
        }
        logState("CLEAR_PENDING_INTERPOLATION", entity, FrozenEntityState.snapshot(entity));
    }

    private static void logState(String stage, EntityLivingBase entity, FrozenEntityState.Snapshot snapshot,
        double renderX, double renderY, double renderZ, float entityYaw, float partialTicks) {
        if (!UralteZauber.isDebugMode() || entity == null || entity.worldObj == null || entity.boundingBox == null) {
            return;
        }
        AxisAlignedBB bounds = entity.boundingBox;
        SupportSample support = findSupport(entity, bounds);
        FrozenEntityInterpolationAccess interpolation = entity instanceof FrozenEntityInterpolationAccess access
            ? access
            : null;
        int pendingSteps = interpolation == null ? -1 : interpolation.uraltezauber$getPendingInterpolationSteps();
        FrozenEntityState.Snapshot frozen = snapshot == null ? FrozenEntityState.Snapshot.THAWED : snapshot;
        UralteZauber.debug(
            "[STATUE_DEBUG] stage={} side={} entity={} id={} uuid={} entityTick={} worldTick={} "
                + "pos=({},{},{}) prev=({},{},{}) last=({},{},{}) render=({},{},{}) "
                + "bbox=({},{},{})->({},{},{}) feet={} renderMinusPosY={} yOffset={} ySize={} onGround={} "
                + "motion=({},{},{}) support=(block={},meta={},top={},gap={}) "
                + "rot=(yaw={}/{},pitch={}/{},head={}/{},body={}/{},renderArg={},partial={}) "
                + "pending=(steps={},pos=({},{},{}),rot=({},{})) "
                + "frozen=(active={},pos=({},{},{}),rot=({},{},{},{}))",
            stage,
            entity.worldObj.isRemote ? "CLIENT" : "SERVER",
            entity.getClass()
                .getName(),
            entity.getEntityId(),
            entity.getUniqueID(),
            entity.ticksExisted,
            entity.worldObj.getTotalWorldTime(),
            number(entity.posX),
            number(entity.posY),
            number(entity.posZ),
            number(entity.prevPosX),
            number(entity.prevPosY),
            number(entity.prevPosZ),
            number(entity.lastTickPosX),
            number(entity.lastTickPosY),
            number(entity.lastTickPosZ),
            number(renderX),
            number(renderY),
            number(renderZ),
            number(bounds.minX),
            number(bounds.minY),
            number(bounds.minZ),
            number(bounds.maxX),
            number(bounds.maxY),
            number(bounds.maxZ),
            number(bounds.minY),
            number(Double.isFinite(renderY) ? renderY - entity.posY : Double.NaN),
            number(entity.yOffset),
            number(entity.ySize),
            entity.onGround,
            number(entity.motionX),
            number(entity.motionY),
            number(entity.motionZ),
            support.blockName,
            support.metadata,
            number(support.top),
            number(support.gap),
            number(entity.rotationYaw),
            number(entity.prevRotationYaw),
            number(entity.rotationPitch),
            number(entity.prevRotationPitch),
            number(entity.rotationYawHead),
            number(entity.prevRotationYawHead),
            number(entity.renderYawOffset),
            number(entity.prevRenderYawOffset),
            number(entityYaw),
            number(partialTicks),
            pendingSteps,
            number(interpolation == null ? Double.NaN : interpolation.uraltezauber$getPendingX()),
            number(interpolation == null ? Double.NaN : interpolation.uraltezauber$getPendingY()),
            number(interpolation == null ? Double.NaN : interpolation.uraltezauber$getPendingZ()),
            number(interpolation == null ? Double.NaN : interpolation.uraltezauber$getPendingYaw()),
            number(interpolation == null ? Double.NaN : interpolation.uraltezauber$getPendingPitch()),
            frozen.frozen(),
            number(frozen.x()),
            number(frozen.y()),
            number(frozen.z()),
            number(frozen.yaw()),
            number(frozen.pitch()),
            number(frozen.headYaw()),
            number(frozen.bodyYaw()));
    }

    private static SupportSample findSupport(EntityLivingBase entity, AxisAlignedBB bounds) {
        World world = entity.worldObj;
        double feet = bounds.minY;
        double inset = Math.min(0.0001, Math.max(0, (bounds.maxX - bounds.minX) * 0.1));
        AxisAlignedBB probe = AxisAlignedBB.getBoundingBox(
            bounds.minX + inset,
            feet - 1.01,
            bounds.minZ + inset,
            bounds.maxX - inset,
            feet + 0.05,
            bounds.maxZ - inset);
        double highest = Double.NEGATIVE_INFINITY;
        String blockName = "none";
        int metadata = -1;
        try {
            int minimumX = MathHelper.floor_double(probe.minX);
            int maximumX = MathHelper.floor_double(probe.maxX);
            int minimumY = Math.max(0, MathHelper.floor_double(probe.minY));
            int maximumY = Math.min(world.getHeight() - 1, MathHelper.floor_double(probe.maxY));
            int minimumZ = MathHelper.floor_double(probe.minZ);
            int maximumZ = MathHelper.floor_double(probe.maxZ);
            List<AxisAlignedBB> collisions = new ArrayList<>();
            for (int x = minimumX; x <= maximumX; x++) {
                for (int y = minimumY; y <= maximumY; y++) {
                    for (int z = minimumZ; z <= maximumZ; z++) {
                        Block block = world.getBlock(x, y, z);
                        int firstCollision = collisions.size();
                        block.addCollisionBoxesToList(world, x, y, z, probe, collisions, entity);
                        for (int index = firstCollision; index < collisions.size(); index++) {
                            AxisAlignedBB collision = collisions.get(index);
                            if (collision.maxY > highest && collision.maxY <= feet + 0.05) {
                                highest = collision.maxY;
                                Object registryName = Block.blockRegistry.getNameForObject(block);
                                blockName = registryName == null ? block.getClass()
                                    .getName() : registryName.toString();
                                metadata = world.getBlockMetadata(x, y, z);
                            }
                        }
                    }
                }
            }
        } catch (RuntimeException exception) {
            return new SupportSample(
                "diagnostic_error:" + exception.getClass()
                    .getSimpleName(),
                -1,
                Double.NaN,
                Double.NaN);
        }
        return highest == Double.NEGATIVE_INFINITY ? new SupportSample(blockName, metadata, Double.NaN, Double.NaN)
            : new SupportSample(blockName, metadata, highest, feet - highest);
    }

    private static String number(double value) {
        return Double.isFinite(value) ? String.format(Locale.ROOT, "%.6f", value) : "n/a";
    }

    private static final class SupportSample {

        private final String blockName;
        private final int metadata;
        private final double top;
        private final double gap;

        private SupportSample(String blockName, int metadata, double top, double gap) {
            this.blockName = blockName;
            this.metadata = metadata;
            this.top = top;
            this.gap = gap;
        }
    }

    private FrozenEntityDiagnostics() {}
}
