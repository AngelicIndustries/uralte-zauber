package industries.angelic.uraltezauber.common.spell.behavior;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.common.entity.EntityDecay;
import industries.angelic.uraltezauber.common.spell.DecayStats;
import industries.angelic.uraltezauber.common.world.CollisionSurface;

/** Official floor ray and randomized nearby-patch placement for Decay. */
public final class DecayBehavior extends RaySpellBehavior {

    private static final double PATCH_RADIUS = 1;
    private static final double SUPPORT_SAMPLE_INSET = 1D / 16;
    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.decay";
    private static final float CAST_SOUND_VOLUME = 1;
    private static final float CAST_SOUND_PITCH = 1.1F;
    private static final float CAST_SOUND_PITCH_VARIATION = 0.1F;

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        return false;
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        if (!liesOn(context.getWorld(), hit)) {
            return false;
        }
        DecayStats stats = DecayStats.resolve(context.getProfile());
        if (!stats.isSupported()) {
            return false;
        }

        Vec3 origin = hit.hitVec;
        int originX = MathHelper.floor_double(origin.xCoord);
        int originY = MathHelper.floor_double(origin.yCoord);
        int originZ = MathHelper.floor_double(origin.zCoord);

        EntityDecay primary = createPatch(
            context,
            origin.xCoord,
            origin.yCoord,
            origin.zCoord,
            stats.getDuration(),
            stats.getEffectDuration());
        if (!context.getWorld()
            .spawnEntityInWorld(primary)) {
            return false;
        }

        List<FloorPosition> candidates = findNearbyFloors(
            context.getWorld(),
            originX,
            originY,
            originZ,
            stats.getHorizontalRange(),
            stats.getVerticalRange());
        for (int index = 0; index < stats.getAdditionalPatchCount() && !candidates.isEmpty(); index++) {
            FloorPosition position = candidates.get(context.getWorld().rand.nextInt(candidates.size()));
            context.getWorld()
                .spawnEntityInWorld(
                    createPatch(
                        context,
                        position.x() + 0.5,
                        position.y(),
                        position.z() + 0.5,
                        stats.getDuration(),
                        stats.getEffectDuration()));
        }
        return true;
    }

    /** Decay spreads only from the top of a block. */
    @Override
    protected String refuseBlock(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        return liesOn(context.getWorld(), hit) ? null : "message.uraltezauber.cast.top_face";
    }

    /** Whether the first patch can lie where the ray strikes: on a top face, not inside a full block. */
    private static boolean liesOn(World world, MovingObjectPosition hit) {
        return hit.sideHit == ForgeDirection.UP.ordinal() && hit.hitVec != null
            && !isNormalCube(
                world,
                MathHelper.floor_double(hit.hitVec.xCoord),
                MathHelper.floor_double(hit.hitVec.yCoord),
                MathHelper.floor_double(hit.hitVec.zCoord));
    }

    @Override
    protected boolean blocksOnly() {
        return true;
    }

    @Override
    protected boolean ignoreUncollidables() {
        return false;
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        float pitch = CAST_SOUND_PITCH + CAST_SOUND_PITCH_VARIATION * (context.getWorld().rand.nextFloat() - 0.5F);
        SpellBehaviorEffects.playSound(context, CAST_SOUND, CAST_SOUND_VOLUME, pitch);
    }

    private static EntityDecay createPatch(SpellCastContext context, double x, double y, double z, int lifetime,
        int effectDuration) {
        return new EntityDecay(context.getWorld(), context.getOwner(), x, y, z, lifetime, effectDuration);
    }

    private static List<FloorPosition> findNearbyFloors(World world, int originX, int originY, int originZ,
        int horizontalRange, int verticalRange) {
        List<FloorPosition> candidates = new ArrayList<>();
        for (int offsetX = -horizontalRange; offsetX <= horizontalRange; offsetX++) {
            for (int offsetZ = -horizontalRange; offsetZ <= horizontalRange; offsetZ++) {
                int x = originX + offsetX;
                int z = originZ + offsetZ;
                Double y = nearestFloor(world, x, originY, z, verticalRange);
                if (y != null && supportsPatchFootprint(world, x + 0.5, y, z + 0.5)) {
                    candidates.add(new FloorPosition(x, y, z));
                }
            }
        }
        return candidates;
    }

    /** Ports Wizardry's lower-first, double-sided floor scan while respecting partial-block collision height. */
    static Double nearestFloor(World world, int x, int originY, int z, int range) {
        Double surface = null;
        int currentBest = Integer.MAX_VALUE;
        for (int offset = -range; offset <= range && offset < currentBest; offset++) {
            int y = originY + offset;
            Double collisionTop = CollisionSurface.topOfBlock(world, x, y, z);
            if (collisionTop != null && !blocksMovement(world, x, y + 1, z)) {
                surface = collisionTop;
                currentBest = Math.abs(offset);
            }
        }
        return surface;
    }

    /** A two-block decal must not balance on one block while the rest hangs over a ledge. */
    static boolean supportsPatchFootprint(World world, double centerX, double surfaceY, double centerZ) {
        double sampleOffset = PATCH_RADIUS - SUPPORT_SAMPLE_INSET;
        double[] offsets = { -sampleOffset, 0, sampleOffset };
        for (double offsetX : offsets) {
            for (double offsetZ : offsets) {
                if (!CollisionSurface.supportsPoint(world, centerX + offsetX, surfaceY, centerZ + offsetZ)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean blocksMovement(World world, int x, int y, int z) {
        Material material = world.getBlock(x, y, z)
            .getMaterial();
        return material.blocksMovement();
    }

    private static boolean isNormalCube(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        return block != null && block.isNormalCube(world, x, y, z);
    }

    private static final class FloorPosition {

        private final int x;
        private final double y;
        private final int z;

        private FloorPosition(int x, double y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        private int x() {
            return x;
        }

        private double y() {
            return y;
        }

        private int z() {
            return z;
        }
    }
}
