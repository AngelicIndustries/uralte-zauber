package org.fentanylsolutions.uraltezauber.client.render;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.statue.FrozenEntityDiagnostics;
import org.fentanylsolutions.uraltezauber.common.statue.FrozenEntityState;
import org.fentanylsolutions.uraltezauber.common.statue.StatuePose;

import com.github.bsideup.jabel.Desugar;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Keeps the last actually rendered pose so statue conversion does not visibly snap to a tick boundary. */
@SideOnly(Side.CLIENT)
public final class StatuePoseCache {

    private static final long RECENT_POSE_NANOS = 2_000_000_000L;
    private static final Map<World, WorldPoses> WORLD_POSES = new WeakHashMap<>();

    public static synchronized void capture(EntityLivingBase entity, double x, double y, double z, float entityYaw,
        float partialTicks) {
        if (entity == null || entity.worldObj == null || FrozenEntityState.isFrozen(entity)) {
            return;
        }
        FrozenEntityDiagnostics.logNormalCreeperRender(entity, x, y, z, entityYaw, partialTicks);
        WorldPoses poses = WORLD_POSES.computeIfAbsent(entity.worldObj, ignored -> new WorldPoses());
        int entityId = entity.getEntityId();
        Integer thawFrames = poses.thawRenderFrames.get(entityId);
        if (thawFrames != null) {
            FrozenEntityDiagnostics.logPostThawRender(entity, x, y, z, entityYaw, partialTicks);
            if (thawFrames <= 1) {
                poses.thawRenderFrames.remove(entityId);
            } else {
                poses.thawRenderFrames.put(entityId, thawFrames - 1);
            }
        }
        StatuePose released = poses.heldStatues.remove(entity.getUniqueID());
        poses.heldAnimationPartial.remove(entity.getUniqueID());
        float visibleYaw = entityYaw;
        if (released != null) {
            UralteZauber.debug(
                "[STATUE_DEBUG] stage=CLIENT_VISUAL_RELEASE entity={} id={} raw={} held={}",
                entity.getClass()
                    .getName(),
                entity.getEntityId(),
                poseString(currentPose(entity)),
                poseString(released));
            applyReleasedRotation(entity, released);
            visibleYaw = released.yaw();
            poses.thawRenderFrames.put(entityId, 8);
        }
        long now = System.nanoTime();
        poses.recent.put(
            entityId,
            new TimedPose(
                interpolate(entity, x, y, z, visibleYaw, partialTicks),
                now,
                MathHelper.clamp_float(partialTicks, 0, 1)));
        if (++poses.capturesSincePrune >= 256) {
            poses.recent.values()
                .removeIf(timed -> now - timed.capturedAtNanos() > RECENT_POSE_NANOS);
            poses.capturesSincePrune = 0;
        }
    }

    /**
     * Freeze the whole living-model animation clock, not just individual species' interpolation fields.
     * Render coordinates have already been interpolated by RenderManager and remain free to fall/bob.
     */
    public static synchronized float animationPartial(EntityLivingBase entity, float current) {
        EntityLivingBase owner = org.fentanylsolutions.uraltezauber.common.statue.MultipartEntitySupport
            .resolveLivingOwner(entity);
        if (owner == null || owner.worldObj == null || !FrozenEntityState.isFrozen(owner)) return current;
        WorldPoses poses = WORLD_POSES.computeIfAbsent(owner.worldObj, ignored -> new WorldPoses());
        Float held = poses.heldAnimationPartial.get(owner.getUniqueID());
        if (held == null) {
            TimedPose recent = poses.recent.get(owner.getEntityId());
            held = recent != null && System.nanoTime() - recent.capturedAtNanos() <= RECENT_POSE_NANOS
                ? recent.partialTicks()
                : 0;
            poses.heldAnimationPartial.put(owner.getUniqueID(), held);
        }
        return held;
    }

    /** Updates every live statue material through one held-pose lifecycle. */
    public static synchronized FrozenEntityState.Snapshot applyFrozenState(EntityLivingBase entity,
        FrozenEntityState.Snapshot snapshot) {
        if (entity == null || entity.worldObj == null) {
            return snapshot;
        }
        if (snapshot == null || !snapshot.frozen()) {
            release(entity);
            return FrozenEntityState.Snapshot.THAWED;
        }
        WorldPoses poses = WORLD_POSES.computeIfAbsent(entity.worldObj, ignored -> new WorldPoses());
        int entityId = entity.getEntityId();
        poses.thawRenderFrames.remove(entityId);
        StatuePose frozen = hold(entity, snapshot.pose());
        UralteZauber.debug(
            "[STATUE_DEBUG] stage=CLIENT_VISUAL_FREEZE entity={} id={} server={} held={}",
            entity.getClass()
                .getName(),
            entity.getEntityId(),
            poseString(snapshot.pose()),
            poseString(frozen));
        return new FrozenEntityState.Snapshot(
            snapshot.material(),
            snapshot.expiresAt(),
            snapshot.hitsRemaining(),
            snapshot.dimension(),
            frozen);
    }

    /** Pins any statue to the most recent rendered frame and its authoritative grounded Y coordinate. */
    public static synchronized StatuePose hold(EntityLivingBase entity, StatuePose authoritative) {
        if (entity == null || entity.worldObj == null) {
            return authoritative;
        }
        WorldPoses poses = WORLD_POSES.computeIfAbsent(entity.worldObj, ignored -> new WorldPoses());
        StatuePose held = poses.heldStatues.get(entity.getUniqueID());
        if (held != null) {
            // Buoyancy moves the authoritative anchor without changing the captured visual facing/animation.
            if (held.y() != authoritative.y()) {
                held = new StatuePose(
                    held.x(),
                    authoritative.y(),
                    held.z(),
                    held.yaw(),
                    held.pitch(),
                    held.headYaw(),
                    held.bodyYaw());
                poses.heldStatues.put(entity.getUniqueID(), held);
            }
            return held;
        }
        StatuePose resolved = resolveHeldPose(recentPose(poses, entity.getEntityId()), authoritative);
        poses.heldStatues.put(entity.getUniqueID(), resolved);
        return resolved;
    }

    public static synchronized void release(EntityLivingBase entity) {
        if (entity == null || entity.worldObj == null) {
            return;
        }
        WorldPoses poses = WORLD_POSES.get(entity.worldObj);
        if (poses == null) {
            return;
        }
        int entityId = entity.getEntityId();
        StatuePose held = poses.heldStatues.remove(entity.getUniqueID());
        poses.heldAnimationPartial.remove(entity.getUniqueID());
        if (held == null) {
            return;
        }
        UralteZauber.debug(
            "[STATUE_DEBUG] stage=CLIENT_VISUAL_RELEASE entity={} id={} raw={} held={}",
            entity.getClass()
                .getName(),
            entity.getEntityId(),
            poseString(currentPose(entity)),
            poseString(held));
        applyReleasedRotation(entity, held);
        poses.thawRenderFrames.put(entityId, 8);
    }

    static StatuePose resolveHeldPose(StatuePose recent, StatuePose authoritative) {
        return recent == null ? authoritative
            : new StatuePose(
                recent.x(),
                authoritative.y(),
                recent.z(),
                recent.yaw(),
                recent.pitch(),
                recent.headYaw(),
                recent.bodyYaw());
    }

    static void applyReleasedRotation(EntityLivingBase entity, StatuePose pose) {
        if (entity == null || pose == null) {
            return;
        }
        pose.releaseTo(entity);
    }

    static StatuePose interpolate(EntityLivingBase entity, double x, double y, double z, float entityYaw,
        float partialTicks) {
        float progress = MathHelper.clamp_float(partialTicks, 0, 1);
        return new StatuePose(
            x,
            y,
            z,
            entityYaw,
            entity.prevRotationPitch + (entity.rotationPitch - entity.prevRotationPitch) * progress,
            interpolateAngle(entity.prevRotationYawHead, entity.rotationYawHead, progress),
            interpolateAngle(entity.prevRenderYawOffset, entity.renderYawOffset, progress));
    }

    static float interpolateAngle(float previous, float current, float partialTicks) {
        return previous + MathHelper.wrapAngleTo180_float(current - previous) * partialTicks;
    }

    private static StatuePose currentPose(EntityLivingBase entity) {
        return StatuePose.capture(entity);
    }

    private static String poseString(StatuePose pose) {
        return pose == null ? "none"
            : String.format(
                java.util.Locale.ROOT,
                "pos=(%.6f,%.6f,%.6f),rot=(%.6f,%.6f,%.6f,%.6f)",
                pose.x(),
                pose.y(),
                pose.z(),
                pose.yaw(),
                pose.pitch(),
                pose.headYaw(),
                pose.bodyYaw());
    }

    private static StatuePose recentPose(WorldPoses poses, int entityId) {
        TimedPose timed = poses.recent.get(entityId);
        if (timed == null) {
            return null;
        }
        if (System.nanoTime() - timed.capturedAtNanos() <= RECENT_POSE_NANOS) {
            return timed.pose();
        }
        poses.recent.remove(entityId);
        return null;
    }

    @Desugar
    private record TimedPose(StatuePose pose, long capturedAtNanos, float partialTicks) {}

    private static final class WorldPoses {

        private final Map<Integer, TimedPose> recent = new HashMap<>();
        private final Map<UUID, StatuePose> heldStatues = new HashMap<>();
        private final Map<UUID, Float> heldAnimationPartial = new HashMap<>();
        private final Map<Integer, Integer> thawRenderFrames = new HashMap<>();
        private int capturesSincePrune;
    }

    private StatuePoseCache() {}
}
