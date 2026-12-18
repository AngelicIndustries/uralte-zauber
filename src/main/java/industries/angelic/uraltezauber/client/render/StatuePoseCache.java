package industries.angelic.uraltezauber.client.render;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import com.github.bsideup.jabel.Desugar;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.common.statue.FrozenEntityDiagnostics;
import industries.angelic.uraltezauber.common.statue.FrozenEntityState;
import industries.angelic.uraltezauber.common.statue.StatuePose;

/** Keeps the last actually rendered pose so statue conversion does not visibly snap to a tick boundary. */
@SideOnly(Side.CLIENT)
public final class StatuePoseCache {

    private static final long RECENT_POSE_NANOS = 2_000_000_000L;
    /** How long a new statue takes to settle from its last drawn place onto the server's, where it collides. */
    static final long GLIDE_NANOS = 250_000_000L;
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
        poses.glides.remove(entity.getUniqueID());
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
        EntityLivingBase owner = industries.angelic.uraltezauber.common.statue.MultipartEntitySupport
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
        boolean fresh = !poses.heldStatues.containsKey(entity.getUniqueID());
        if (fresh) poses.frames.put(entity.getUniqueID(), new double[] { entity.posX, entity.posY, entity.posZ });
        StatuePose anchor = snapshot.pose();
        if (entity instanceof EntityPlayerSP) {
            // The server sends feet Y. Entity.setPosition subtracts the local player's eye offset again.
            anchor = new StatuePose(
                anchor.x(),
                anchor.y() + entity.yOffset - entity.ySize,
                anchor.z(),
                entity.rotationYaw,
                entity.rotationPitch,
                entity.rotationYawHead,
                entity.renderYawOffset);
        }
        StatuePose visual = hold(entity, anchor);
        // The entity stands where the server has it, so client and server collide against the same box; only the
        // drawn statue starts from its last rendered place and glides the rest of the way.
        StatuePose frozen = new StatuePose(
            snapshot.x(),
            visual.y(),
            snapshot.z(),
            visual.yaw(),
            visual.pitch(),
            visual.headYaw(),
            visual.bodyYaw());
        if (fresh && (visual.x() != frozen.x() || visual.z() != frozen.z())) {
            poses.glides.put(
                entity.getUniqueID(),
                new Glide(visual.x() - frozen.x(), visual.z() - frozen.z(), System.nanoTime()));
        }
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
        StatuePose resolved = entity instanceof EntityPlayerSP ? authoritative
            : resolveHeldPose(recentPose(poses, entity.getEntityId()), authoritative);
        poses.heldStatues.put(entity.getUniqueID(), resolved);
        return resolved;
    }

    /** How far from its entity a new statue is still drawn, gliding onto it, or null once it has settled. */
    public static synchronized double[] glideOffset(EntityLivingBase entity) {
        if (entity == null || entity.worldObj == null) return null;
        WorldPoses poses = WORLD_POSES.get(entity.worldObj);
        Glide glide = poses == null ? null : poses.glides.get(entity.getUniqueID());
        if (glide == null) return null;
        double remaining = glideRemaining(System.nanoTime() - glide.startNanos());
        if (remaining <= 0 || !FrozenEntityState.isFrozen(entity)) {
            poses.glides.remove(entity.getUniqueID());
            return null;
        }
        return new double[] { glide.dx() * remaining, glide.dz() * remaining };
    }

    /**
     * Where a statue last updated, which it is drawn as being at wherever it has moved since, or null for none. Some
     * mobs keep what they draw in the world's frame, as a long fish's tail follows its path: held there while the
     * statue floats up, it bent the drawn tail down to where the fish had been.
     */
    public static synchronized double[] drawnFrame(EntityLivingBase entity) {
        if (entity == null || entity.worldObj == null) return null;
        WorldPoses poses = WORLD_POSES.get(entity.worldObj);
        return poses == null ? null : poses.frames.get(entity.getUniqueID());
    }

    /** Takes where a statue is now as where it last updated, as after the one update a client gives a statue. */
    public static synchronized void updatedHere(EntityLivingBase entity) {
        if (entity == null || entity.worldObj == null) return;
        WORLD_POSES.computeIfAbsent(entity.worldObj, ignored -> new WorldPoses()).frames
            .put(entity.getUniqueID(), new double[] { entity.posX, entity.posY, entity.posZ });
    }

    /** The share of the glide still ahead after {@code elapsedNanos}, easing out as a skid does. */
    static double glideRemaining(long elapsedNanos) {
        if (elapsedNanos >= GLIDE_NANOS) return 0;
        double left = 1 - Math.max(0, elapsedNanos) / (double) GLIDE_NANOS;
        return left * left;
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
        poses.glides.remove(entity.getUniqueID());
        poses.frames.remove(entity.getUniqueID());
        StatueModelPose.forget(entity);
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
    private record Glide(double dx, double dz, long startNanos) {}

    @Desugar
    private record TimedPose(StatuePose pose, long capturedAtNanos, float partialTicks) {}

    private static final class WorldPoses {

        private final Map<Integer, TimedPose> recent = new HashMap<>();
        private final Map<UUID, StatuePose> heldStatues = new HashMap<>();
        private final Map<UUID, Float> heldAnimationPartial = new HashMap<>();
        private final Map<UUID, Glide> glides = new HashMap<>();
        private final Map<UUID, double[]> frames = new HashMap<>();
        private final Map<Integer, Integer> thawRenderFrames = new HashMap<>();
        private int capturesSincePrune;
    }

    private StatuePoseCache() {}
}
