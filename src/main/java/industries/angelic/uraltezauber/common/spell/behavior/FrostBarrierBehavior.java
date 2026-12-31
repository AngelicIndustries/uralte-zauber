package industries.angelic.uraltezauber.common.spell.behavior;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.entity.EntityIceBarrier;
import industries.angelic.uraltezauber.common.protection.SpellProtections;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.world.CollisionSurface;
import industries.angelic.uraltezauber.config.GameplayConfig;

public final class FrostBarrierBehavior
    implements SpellBehavior, industries.angelic.uraltezauber.common.magic.PricedSpell {

    /**
     * The wall's arc: its pieces stand this far around a point this far behind the caster, so that the middle one
     * rises two blocks ahead, each the given angle in radians from the next.
     */
    public static final double ARC_BEHIND = 8, ARC_RADIUS = 10, PIECE_ANGLE = 0.14;

    @Override
    public boolean supportsOrigin(SpellCastOrigin origin) {
        return true;
    }

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return SpellBehaviorEffects.supportsDirectedCast(origin, source);
    }

    @Override
    public boolean cast(SpellCastContext context) {
        if (context.hasCaster() && !context.requireCaster().onGround) return false;
        double y = context.hasCaster() ? context.requireCaster().boundingBox.minY : context.getY();
        double dx = context.getDirection().xCoord, dz = context.getDirection().zCoord,
            length = Math.sqrt(dx * dx + dz * dz);
        if (length < 1e-6) return false;
        dx /= length;
        dz /= length;
        int duration = context.getProfile()
            .scale(BuiltInSpellProperties.DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        if (duration <= 0 || duration > 72000) return false;
        // As many pieces either side of the middle as its width gives, and a wand's potency adds
        int count = (context.getProfile()
            .base(BuiltInSpellProperties.BARRIER_WIDTH) + 1) / 2 + barrierHalfCount(
                context.getProfile()
                    .getModifiers()
                    .get(BuiltInSpellModifiers.POTENCY))
            - barrierHalfCount(1);
        double centerX = context.getX() - dx * ARC_BEHIND, centerZ = context.getZ() - dz * ARC_BEHIND;
        var world = context.getWorld();
        List<EntityIceBarrier> pending = new ArrayList<>();
        for (int index = 0; index < count; index++) for (int side = -1; side <= 1; side += 2) {
            if (index == 0 && side == 1) continue;
            double angle = index * side * PIECE_ANGLE, vx = dx * Math.cos(angle) - dz * Math.sin(angle),
                vz = dx * Math.sin(angle) + dz * Math.cos(angle);
            double x = centerX + vx * ARC_RADIUS, z = centerZ + vz * ARC_RADIUS;
            Double floor = findFloor(world, x, y, z);
            if (floor == null || !SpellProtections.canEditBlock(
                context.getOwner(),
                world,
                MathHelper.floor_double(x),
                MathHelper.floor_double(floor - 0.01),
                MathHelper.floor_double(z))) continue;
            float scale = 1.5F - (float) index / count * 0.5F;
            var full = AxisAlignedBB
                .getBoundingBox(x - scale, floor, z - scale, x + scale, floor + 1.05 * scale, z + scale);
            // One sinking away, as one let go for this cast does, no longer holds its place
            boolean taken = false;
            for (Object other : world.getEntitiesWithinAABB(EntityIceBarrier.class, full))
                taken |= !((EntityIceBarrier) other).isEnding();
            if (taken) continue;
            var barrier = new EntityIceBarrier(world);
            barrier.initializeBarrier(
                context.getOwner(),
                x,
                floor,
                z,
                duration,
                scale,
                1 + index * 3,
                (float) Math.toDegrees(Math.atan2(-vx, vz)));
            barrier.setThinness((float) (count * 2 - 1) / EntityIceBarrier.REFERENCE_PIECES);
            pending.add(barrier);
        }
        int spawned = 0;
        for (var barrier : pending) if (world.spawnEntityInWorld(barrier)) spawned++;
        if (spawned == 0) return false;
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell.frost_barrier", 1, 1);
        return true;
    }

    static int barrierHalfCount(double potency) {
        return 1 + Math.max(
            1,
            Math.min(
                16,
                (int) Math
                    .floor((potency - 1) / Math.max(0.001, GameplayConfig.elementalWandPotencyIncreasePerTier) + 0.5)));
    }

    private static Double findFloor(World world, double x, double y, double z) {
        int bx = MathHelper.floor_double(x), by = MathHelper.floor_double(y), bz = MathHelper.floor_double(z);
        Double best = null;
        double distance = Double.MAX_VALUE;
        for (int dy = -4; dy <= 3; dy++) {
            int blockY = by + dy;
            if (!world.blockExists(bx, blockY, bz) || !world.blockExists(bx, blockY + 1, bz)) continue;
            var block = world.getBlock(bx, blockY, bz);
            if (!block.isNormalCube() || world.getBlock(bx, blockY + 1, bz)
                .getMaterial()
                .blocksMovement()) continue;
            Double top = CollisionSurface.topOfBlock(world, bx, blockY, bz);
            if (top != null && Math.abs(top - y) < distance) {
                distance = Math.abs(top - y);
                best = top;
            }
        }
        return best;
    }

    /** It needs firm ground under its caster, known before anything is drawn. */
    @Override
    public Price price(net.minecraft.entity.player.EntityPlayer caster,
        industries.angelic.uraltezauber.api.spell.SpellDefinition definition,
        industries.angelic.uraltezauber.common.magic.ChannelProfile profile, int notch) {
        return caster.onGround ? Price.DIAL : Price.refused("message.uraltezauber.cast.airborne");
    }
}
