package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.world.BlockEvent;

import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.block.ModBlocks;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.protection.BlockInteractions;
import industries.angelic.uraltezauber.common.protection.SpellBlockDamage;
import industries.angelic.uraltezauber.common.protection.SpellBlockPlacement;
import industries.angelic.uraltezauber.common.protection.SpellProtections;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.common.tile.TileEntityExpiringSpellBlock;

public final class ConjureBlockBehavior extends RaySpellBehavior {

    @Override
    protected boolean blocksOnly() {
        return true;
    }

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        return false;
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        var world = context.getWorld();
        int x = hit.blockX, y = hit.blockY, z = hit.blockZ;
        boolean removed = false;
        if (dispels(context, hit)) {
            if (!SpellBlockDamage.isAllowed(context.getOwner(), world)
                || !SpellProtections.canEditBlock(context.getOwner(), world, x, y, z)) return false;
            if (context.getCaster() instanceof EntityPlayer player && (!world.canMineBlock(player, x, y, z)
                || !player.canPlayerEdit(x, y, z, hit.sideHit, player.getHeldItem())
                || !BlockInteractions.canInteract(player, world, x, y, z)
                || MinecraftForge.EVENT_BUS.post(
                    new BlockEvent.BreakEvent(
                        x,
                        y,
                        z,
                        world,
                        ModBlocks.SPECTRAL_BLOCK,
                        world.getBlockMetadata(x, y, z),
                        player))))
                return false;
            if (world.getBlock(x, y, z) != ModBlocks.SPECTRAL_BLOCK) return false;
            removed = world.setBlockToAir(x, y, z);
            if (!removed) return false;
        } else {
            ForgeDirection side = ForgeDirection.getOrientation(hit.sideHit);
            x += side.offsetX;
            y += side.offsetY;
            z += side.offsetZ;
            int lifetime = context.getProfile()
                .scale(BuiltInSpellProperties.BLOCK_LIFETIME, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
            if (lifetime <= 0 || !hasRoom(world, x, y, z)) return false;
            if (!SpellBlockPlacement.place(context.getOrigin(), x, y, z, hit.sideHit, ModBlocks.SPECTRAL_BLOCK, 0))
                return false;
            if (world.getTileEntity(x, y, z) instanceof TileEntityExpiringSpellBlock tile) tile.initialize(lifetime);
        }
        UralteZauberNetwork.sendSpellAreaEffect(SpellIds.CONJURE_BLOCK, world, x + 0.5, y + 0.5, z + 0.5, 0.6);
        return true;
    }

    /**
     * Room for a block beside the face it strikes, or a spectral block to dispel for a sneaking caster; on the server,
     * leave to change blocks. Whether the place is protected is left to the cast.
     */
    @Override
    protected String refuseBlock(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        var world = context.getWorld();
        if (!dispels(context, hit)) {
            ForgeDirection side = ForgeDirection.getOrientation(hit.sideHit);
            if (!hasRoom(world, hit.blockX + side.offsetX, hit.blockY + side.offsetY, hit.blockZ + side.offsetZ))
                return "message.uraltezauber.cast.no_room";
        }
        return world.isRemote || SpellBlockDamage.isAllowed(context.getOwner(), world) ? null
            : "message.uraltezauber.cast.no_block_changes";
    }

    /** Whether a sneaking caster strikes a spectral block, which the cast then dispels rather than adds to. */
    private static boolean dispels(SpellCastContext context, MovingObjectPosition hit) {
        return context.hasCaster() && context.requireCaster()
            .isSneaking()
            && context.getWorld()
                .getBlock(hit.blockX, hit.blockY, hit.blockZ) == ModBlocks.SPECTRAL_BLOCK;
    }

    /** Whether a spectral block fits here: a loaded, replaceable block with no tile entity and nothing in the way. */
    private static boolean hasRoom(World world, int x, int y, int z) {
        return world.blockExists(x, y, z) && world.getTileEntity(x, y, z) == null
            && world.getBlock(x, y, z)
                .isReplaceable(world, x, y, z)
            && world.checkNoEntityCollision(AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 1, z + 1));
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell.conjure_block", 0.8F, 1.2F);
    }
}
