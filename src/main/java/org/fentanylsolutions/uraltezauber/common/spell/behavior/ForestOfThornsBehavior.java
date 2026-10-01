package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.util.BlockSnapshot;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.block.ModBlocks;
import org.fentanylsolutions.uraltezauber.common.protection.SpellBlockPlacement;
import org.fentanylsolutions.uraltezauber.common.protection.SpellProtections;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.tile.TileEntityThorns;

/** A protected ring of two-block living thorn plants, not floating collision entities. */
public final class ForestOfThornsBehavior implements SpellBehavior {

    @Override
    public boolean supportsOrigin(SpellCastOrigin origin) {
        return true;
    }

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return SpellBehaviorEffects.supportsDirectedCast(origin, source);
    }

    public static boolean inRing(int x, int z, double radius) {
        double distance = Math.sqrt(x * x + z * z);
        return distance <= radius && distance >= Math.max(0, radius - 1.5);
    }

    @Override
    public boolean cast(SpellCastContext context) {
        var p = context.getProfile();
        double radius = p.scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        int duration = p.scale(BuiltInSpellProperties.DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        float damage = (float) p.scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY);
        if (!Double.isFinite(radius) || radius <= 0 || radius > 16 || duration <= 0 || !Float.isFinite(damage))
            return false;
        int bx = MathHelper.floor_double(
            context.hasCaster() ? context.requireCaster().posX : context.getX() + context.getDirection().xCoord);
        int by = MathHelper.floor_double(
            context.hasCaster() ? context.requireCaster().boundingBox.minY
                : context.getY() + context.getDirection().yCoord);
        int bz = MathHelper.floor_double(
            context.hasCaster() ? context.requireCaster().posZ : context.getZ() + context.getDirection().zCoord);
        boolean placed = false;
        int reach = (int) radius;
        for (int dx = -reach; dx <= reach; dx++) for (int dz = -reach; dz <= reach; dz++) {
            if (!inRing(dx, dz, radius)) continue;
            for (int offset = 0; offset <= reach * 2; offset++) {
                int y = by + (offset % 2 == 0 ? offset / 2 : -(offset + 1) / 2);
                if (place(context, bx + dx, y, bz + dz, duration, damage)) {
                    placed = true;
                    break;
                }
            }
        }
        if (placed) SpellBehaviorEffects.playSound(context, "uraltezauber:spell.forest_of_thorns", 1, 1);
        return placed;
    }

    static boolean place(SpellCastContext context, int x, int y, int z, int duration, float damage) {
        World world = context.getWorld();
        if (y < 1 || y + 1 >= world.getHeight()
            || !world.blockExists(x, y - 1, z)
            || !world.blockExists(x, y + 1, z)
            || !world.getBlock(x, y - 1, z)
                .isNormalCube()
            || !World.doesBlockHaveSolidTopSurface(world, x, y - 1, z)
            || !replaceable(world, x, y, z)
            || !replaceable(world, x, y + 1, z)
            || !SpellProtections.canEditBlock(context.getOwner(), world, x, y, z)
            || !SpellProtections.canEditBlock(context.getOwner(), world, x, y + 1, z)) return false;
        BlockSnapshot lower = BlockSnapshot.getBlockSnapshot(world, x, y, z);
        BlockSnapshot upper = BlockSnapshot.getBlockSnapshot(world, x, y + 1, z);
        if (!SpellBlockPlacement.place(context.getOrigin(), x, y, z, 1, ModBlocks.THORNS, 0)) return false;
        var tile = world.getTileEntity(x, y, z);
        if (!(tile instanceof TileEntityThorns thorns)) {
            if (world.getBlock(x, y, z) == ModBlocks.THORNS) lower.restore(true, false);
            return false;
        }
        thorns.configure(context.getOwner(), duration, damage);
        boolean top = replaceable(world, x, y + 1, z)
            && SpellBlockPlacement.place(context.getOrigin(), x, y + 1, z, 1, ModBlocks.THORNS, 8);
        if (!top || world.getTileEntity(x, y, z) != thorns || !ModBlocks.THORNS.canBlockStay(world, x, y, z)) {
            boolean restoreTop = world.getBlock(x, y + 1, z) == ModBlocks.THORNS;
            if (world.getTileEntity(x, y, z) == thorns) lower.restore(true, false);
            if (restoreTop && (world.getBlock(x, y + 1, z) == ModBlocks.THORNS || world.isAirBlock(x, y + 1, z)))
                upper.restore(true, false);
            return false;
        }
        return true;
    }

    private static boolean replaceable(World world, int x, int y, int z) {
        return world.getTileEntity(x, y, z) == null && world.getBlock(x, y, z)
            .isReplaceable(world, x, y, z);
    }
}
