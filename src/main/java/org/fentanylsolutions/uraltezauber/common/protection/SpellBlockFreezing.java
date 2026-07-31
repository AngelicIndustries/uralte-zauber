package org.fentanylsolutions.uraltezauber.common.protection;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;

/**
 * Official Freeze block transformations routed through the shared protection
 * and rollback path.
 */
public final class SpellBlockFreezing {

    public static boolean freeze(EntityLivingBase caster, World world, int x, int y, int z, int side,
        boolean freezeLava) {
        return freeze(caster, OwnerIdentity.of(caster), world, x, y, z, side, freezeLava);
    }

    public static boolean freeze(SpellCastOrigin origin, int x, int y, int z, int side, boolean freezeLava) {
        return freeze(origin.getCaster(), origin.getOwner(), origin.getWorld(), x, y, z, side, freezeLava);
    }

    private static boolean freeze(EntityLivingBase caster, OwnerIdentity owner, World world, int x, int y, int z,
        int side, boolean freezeLava) {
        Block block = world.getBlock(x, y, z);
        int metadata = world.getBlockMetadata(x, y, z);
        if ((block == Blocks.water || block == Blocks.flowing_water) && metadata == 0) {
            return SpellBlockPlacement.place(caster, owner, world, x, y, z, side, Blocks.ice, 0);
        }
        if (freezeLava && (block == Blocks.lava || block == Blocks.flowing_lava)) {
            Block frozen = metadata == 0 ? Blocks.obsidian : Blocks.cobblestone;
            return SpellBlockPlacement.place(caster, owner, world, x, y, z, side, frozen, 0);
        }

        int snowY = y + 1;
        Block above = world.getBlock(x, snowY, z);
        if ((world.isAirBlock(x, snowY, z) || above.isReplaceable(world, x, snowY, z))
            && Blocks.snow_layer.canPlaceBlockAt(world, x, snowY, z)) {
            return SpellBlockPlacement.place(caster, owner, world, x, snowY, z, 1, Blocks.snow_layer, 0);
        }
        return false;
    }

    private SpellBlockFreezing() {}
}
