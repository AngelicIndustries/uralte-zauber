package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.entity.EntityIceBarrier;
import org.fentanylsolutions.uraltezauber.common.protection.SpellProtections;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.world.CollisionSurface;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

public final class FrostBarrierBehavior implements SpellBehavior {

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
        int count = barrierHalfCount(
            context.getProfile()
                .getModifiers()
                .get(BuiltInSpellModifiers.POTENCY));
        double centerX = context.getX() - dx * 8, centerZ = context.getZ() - dz * 8;
        var world = context.getWorld();
        List<EntityIceBarrier> pending = new ArrayList<>();
        for (int index = 0; index < count; index++) for (int side = -1; side <= 1; side += 2) {
            if (index == 0 && side == 1) continue;
            double angle = index * side * 0.14, vx = dx * Math.cos(angle) - dz * Math.sin(angle),
                vz = dx * Math.sin(angle) + dz * Math.cos(angle);
            double x = centerX + vx * 10, z = centerZ + vz * 10;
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
            if (!world.getEntitiesWithinAABB(EntityIceBarrier.class, full)
                .isEmpty()) continue;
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
}
