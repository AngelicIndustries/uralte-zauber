package org.fentanylsolutions.uraltezauber.compat.dimdoors;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.BlockEvent;

import org.dimdev.dimdoors.api.DimDoorsLinks;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.protection.BlockInteractions;
import org.fentanylsolutions.uraltezauber.common.protection.SpellBlockDamage;
import org.fentanylsolutions.uraltezauber.common.protection.SpellBlockPlacement;
import org.fentanylsolutions.uraltezauber.common.protection.SpellProtections;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.behavior.RaySpellBehavior;

/**
 * Spectral Warp Door: conjures a {@link BlockSpectralWarpDoor} on the block pointed at, facing the caster. As with a
 * Warp Door placed by hand, it leads out of a pocket dimension, or uses the link of a rift it is set on. Sneak-casting
 * at one dispels it.
 */
public final class SpectralWarpDoorBehavior extends RaySpellBehavior {

    @Override
    protected boolean blocksOnly() {
        return true;
    }

    /** Rifts only stop a ray that stops at liquids, as when a Warp Door is placed by hand. */
    @Override
    protected boolean hitLiquids() {
        return true;
    }

    /** Rifts have no collision box either. */
    @Override
    protected boolean ignoreUncollidables() {
        return false;
    }

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        return false;
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        if (!(context.getCaster() instanceof EntityPlayer player)) return false;
        World world = context.getWorld();
        BlockSpectralWarpDoor door = DimDoorsContent.SPECTRAL_WARP_DOOR;
        int x = hit.blockX, y = hit.blockY, z = hit.blockZ;
        if (player.isSneaking() && world.getBlock(x, y, z) == door) return dispel(context, player, world, x, y, z, hit);
        boolean onRift = DimDoorsLinks.isRift(world, x, y, z) && DimDoorsLinks.hasLink(world, x, y, z);
        int lower;
        if (onRift) {
            // The door's upper half takes the rift's place
            lower = y - 1;
        } else {
            // A Warp Door leads out of a pocket, and nothing tunnels out of a personal one
            Block target = world.getBlock(x, y, z);
            if (target.getMaterial()
                .isLiquid() || !DimDoorsLinks.isPocket(world)
                || DimDoorsLinks.isPersonalPocket(world)) return false;
            // Like a door placed by hand, it replaces tall grass or snow, or else stands on the top face
            if (target.isReplaceable(world, x, y, z)) lower = y;
            else if (hit.sideHit == 1) lower = y + 1;
            else return false;
        }
        int upper = lower + 1;
        int duration = context.getProfile()
            .scale(BuiltInSpellProperties.DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        if (duration <= 0 || !free(world, x, lower, z)
            || !onRift && !free(world, x, upper, z)
            || !world.checkNoEntityCollision(AxisAlignedBB.getBoundingBox(x, lower, z, x + 1, upper + 1, z + 1)))
            return false;
        // Facing and hinge as for a door placed by hand
        int orientation = MathHelper.floor_double((player.rotationYaw + 180F) * 4F / 360F - 0.5D) & 3;
        int hinge = hinge(world, x, lower, z, orientation, door);
        if (!SpellBlockPlacement.place(context.getOrigin(), x, lower, z, 1, door, orientation)) return false;
        if (!SpellBlockPlacement.place(context.getOrigin(), x, upper, z, 1, door, 8 | hinge)
            || !(world.getTileEntity(x, upper, z) instanceof TileEntitySpectralWarpDoor tile)) {
            if (world.getBlock(x, lower, z) == door) world.setBlockToAir(x, lower, z);
            return false;
        }
        tile.initialize(world.getTotalWorldTime() + duration, onRift);
        world.playSoundEffect(x + .5, lower + 1, z + .5, "uraltezauber:spell.spectral_warp_door", 1, 1);
        return true;
    }

    /**
     * The hinge {@code ItemDoor.placeDoorBlock} gives a door with its lower half at {@code x, y, z}: towards a door
     * like it on one side, or else towards the more solid side.
     */
    private static int hinge(World world, int x, int y, int z, int orientation, Block door) {
        int dx = orientation == 1 ? -1 : orientation == 3 ? 1 : 0;
        int dz = orientation == 0 ? 1 : orientation == 2 ? -1 : 0;
        int left = solid(world, x - dx, y, z - dz) + solid(world, x - dx, y + 1, z - dz);
        int right = solid(world, x + dx, y, z + dz) + solid(world, x + dx, y + 1, z + dz);
        boolean doorLeft = world.getBlock(x - dx, y, z - dz) == door || world.getBlock(x - dx, y + 1, z - dz) == door;
        boolean doorRight = world.getBlock(x + dx, y, z + dz) == door || world.getBlock(x + dx, y + 1, z + dz) == door;
        return doorLeft && !doorRight || right > left ? 1 : 0;
    }

    private static int solid(World world, int x, int y, int z) {
        return world.getBlock(x, y, z)
            .isNormalCube() ? 1 : 0;
    }

    private static boolean free(World world, int x, int y, int z) {
        return world.blockExists(x, y, z) && world.getTileEntity(x, y, z) == null
            && world.getBlock(x, y, z)
                .isReplaceable(world, x, y, z);
    }

    /** Sneak-casting at either half ends the door and the far end of its safe exit, as breaking it would. */
    private static boolean dispel(SpellCastContext context, EntityPlayer player, World world, int x, int y, int z,
        MovingObjectPosition hit) {
        int upper = (world.getBlockMetadata(x, y, z) & 8) != 0 ? y : y + 1;
        if (!SpellBlockDamage.isAllowed(context.getOwner(), world)
            || !SpellProtections.canEditBlock(context.getOwner(), world, x, upper, z)
            || !world.canMineBlock(player, x, upper, z)
            || !player.canPlayerEdit(x, upper, z, hit.sideHit, player.getHeldItem())
            || !BlockInteractions.canInteract(player, world, x, upper, z)
            || MinecraftForge.EVENT_BUS.post(
                new BlockEvent.BreakEvent(
                    x,
                    upper,
                    z,
                    world,
                    DimDoorsContent.SPECTRAL_WARP_DOOR,
                    world.getBlockMetadata(x, upper, z),
                    player)))
            return false;
        if (!(world.getTileEntity(x, upper, z) instanceof TileEntitySpectralWarpDoor door)) return false;
        door.dispel();
        world.playSoundEffect(x + .5, upper, z + .5, "uraltezauber:spell.spectral_warp_door", 1, .7F);
        return true;
    }
}
