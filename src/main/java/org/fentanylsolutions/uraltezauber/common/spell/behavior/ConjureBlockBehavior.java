package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.world.BlockEvent;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.block.ModBlocks;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.protection.BlockInteractions;
import org.fentanylsolutions.uraltezauber.common.protection.SpellBlockDamage;
import org.fentanylsolutions.uraltezauber.common.protection.SpellBlockPlacement;
import org.fentanylsolutions.uraltezauber.common.protection.SpellProtections;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.common.tile.TileEntityExpiringSpellBlock;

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
        if (context.hasCaster() && context.requireCaster()
            .isSneaking() && world.getBlock(x, y, z) == ModBlocks.SPECTRAL_BLOCK) {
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
            if (lifetime <= 0 || !world.blockExists(x, y, z)
                || world.getTileEntity(x, y, z) != null
                || !world.getBlock(x, y, z)
                    .isReplaceable(world, x, y, z)
                || !world.checkNoEntityCollision(AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 1, z + 1)))
                return false;
            if (!SpellBlockPlacement.place(context.getOrigin(), x, y, z, hit.sideHit, ModBlocks.SPECTRAL_BLOCK, 0))
                return false;
            if (world.getTileEntity(x, y, z) instanceof TileEntityExpiringSpellBlock tile) tile.initialize(lifetime);
        }
        UralteZauberNetwork.sendSpellAreaEffect(SpellIds.CONJURE_BLOCK, world, x + 0.5, y + 0.5, z + 0.5, 0.6);
        return true;
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell.conjure_block", 0.8F, 1.2F);
    }
}
