package org.fentanylsolutions.uraltezauber.compat.openblocks;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.common.spell.Resurrection;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import openblocks.api.GraveSpawnEvent;
import openblocks.common.tileentity.TileEntityGrave;

/** A player revived by Resurrection gets their OpenBlocks grave's contents back and stands where it stood. */
public final class OpenBlocksGraveCompat implements Resurrection.GraveKeeper {

    /** Lowest, so the position is final after any other mod has moved the grave. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void graveSpawn(GraveSpawnEvent event) {
        if (event.hasLocation() && event.entityPlayer instanceof EntityPlayerMP player)
            Resurrection.graveSpawned(player, event.getX(), event.getY(), event.getZ());
    }

    @Override
    public boolean holds(EntityPlayerMP owner, World world, int x, int y, int z) {
        return world.getTileEntity(x, y, z) instanceof TileEntityGrave grave && grave.isOwner(owner);
    }

    @Override
    public void reclaim(EntityPlayerMP owner, World world, int x, int y, int z) {
        if (!(world.getTileEntity(x, y, z) instanceof TileEntityGrave grave)) return;
        // The same restore OpenBlocks does for an owner collecting their grave: every item back to its old slot.
        grave.autoEquipAll(owner);
        world.setBlockToAir(x, y, z);
    }
}
