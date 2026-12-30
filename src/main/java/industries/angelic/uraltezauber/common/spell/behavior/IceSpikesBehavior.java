package industries.angelic.uraltezauber.common.spell.behavior;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.common.entity.EntityIceSpike;
import industries.angelic.uraltezauber.common.spell.IceSpikesStats;

/** Official surface-oriented cluster placement for Ice Spikes. */
public final class IceSpikesBehavior extends RaySpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.ice_spikes";
    private static final int MIN_LIFETIME = 30;
    private static final int RANDOM_LIFETIME_TICKS = 15;

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        return false;
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        IceSpikesStats stats = IceSpikesStats.resolve(context.getProfile());
        if (!stats.isSupported()) {
            return false;
        }
        if (!opensOnto(context.getWorld(), hit)) {
            return false;
        }
        ForgeDirection side = ForgeDirection.getOrientation(hit.sideHit);

        Vec3 origin = hit.hitVec;
        spawnSpike(
            context,
            origin.xCoord - side.offsetX,
            origin.yCoord - side.offsetY,
            origin.zCoord - side.offsetZ,
            side,
            stats);

        int additionalSpikes = Math.max(0, stats.getSpikeCount() - 1);
        int surfaceRange = (int) stats.getEffectRadius();
        for (int index = 0; index < additionalSpikes; index++) {
            double radius = 0.5 + context.getWorld().rand.nextDouble() * (stats.getEffectRadius() - 0.5);
            double angle = context.getWorld().rand.nextDouble() * Math.PI * 2;
            Vec3 offset = planarOffset(side, radius, angle);
            double candidateX = origin.xCoord + offset.xCoord;
            double candidateY = origin.yCoord + offset.yCoord;
            double candidateZ = origin.zCoord + offset.zCoord;
            Integer surface = nearestSurface(
                context.getWorld(),
                MathHelper.floor_double(candidateX),
                MathHelper.floor_double(candidateY),
                MathHelper.floor_double(candidateZ),
                side,
                surfaceRange);
            if (surface == null) {
                continue;
            }
            if (side.offsetX != 0) {
                candidateX = surface - side.offsetX;
            } else if (side.offsetY != 0) {
                candidateY = surface - side.offsetY;
            } else {
                candidateZ = surface - side.offsetZ;
            }
            spawnSpike(context, candidateX, candidateY, candidateZ, side, stats);
        }

        return true;
    }

    /** Spikes rise from any face that opens onto room for them. */
    @Override
    protected String refuseBlock(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        return opensOnto(context.getWorld(), hit) ? null : NOTHING_IN_REACH;
    }

    /** Whether the face struck opens onto something other than a full block, for the first spike to rise into. */
    private static boolean opensOnto(World world, MovingObjectPosition hit) {
        ForgeDirection side = ForgeDirection.getOrientation(hit.sideHit);
        return side != ForgeDirection.UNKNOWN && hit.hitVec != null
            && !isNormalCube(world, hit.blockX + side.offsetX, hit.blockY + side.offsetY, hit.blockZ + side.offsetZ);
    }

    @Override
    protected boolean blocksOnly() {
        return true;
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        SpellBehaviorEffects.playSound(context, CAST_SOUND, 1, 1);
    }

    @SuppressWarnings("unchecked")
    private static void spawnSpike(SpellCastContext context, double x, double y, double z, ForgeDirection side,
        IceSpikesStats stats) {
        EntityIceSpike spike = new EntityIceSpike(
            context.getWorld(),
            context.getOwner(),
            x,
            y,
            z,
            side,
            MIN_LIFETIME + context.getWorld().rand.nextInt(RANDOM_LIFETIME_TICKS),
            stats);
        List<EntityIceSpike> overlaps = context.getWorld()
            .getEntitiesWithinAABB(EntityIceSpike.class, spike.boundingBox);
        if (overlaps.isEmpty()) {
            context.getWorld()
                .spawnEntityInWorld(spike);
        }
    }

    static Integer nearestSurface(World world, int startX, int startY, int startZ, ForgeDirection side, int range) {
        if (side == null || side == ForgeDirection.UNKNOWN || range < 0) {
            return null;
        }
        Integer surface = null;
        int currentBest = Integer.MAX_VALUE;
        for (int offset = -range; offset <= range && offset < currentBest; offset++) {
            int x = startX + side.offsetX * offset;
            int y = startY + side.offsetY * offset;
            int z = startZ + side.offsetZ * offset;
            if (!isNormalCube(world, x, y, z)
                || isNormalCube(world, x + side.offsetX, y + side.offsetY, z + side.offsetZ)) {
                continue;
            }
            surface = side.offsetX > 0 ? x + 1
                : side.offsetX < 0 ? x : side.offsetY > 0 ? y + 1 : side.offsetY < 0 ? y : side.offsetZ > 0 ? z + 1 : z;
            currentBest = Math.abs(offset);
        }
        return surface;
    }

    private static Vec3 planarOffset(ForgeDirection side, double radius, double angle) {
        double first = Math.cos(angle) * radius;
        double second = Math.sin(angle) * radius;
        if (side.offsetY != 0) {
            return Vec3.createVectorHelper(first, 0, second);
        }
        if (side.offsetX != 0) {
            return Vec3.createVectorHelper(0, first, second);
        }
        return Vec3.createVectorHelper(first, second, 0);
    }

    private static boolean isNormalCube(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        return block != null && block.isNormalCube(world, x, y, z);
    }
}
