package org.fentanylsolutions.uraltezauber.compat.dimdoors;

import net.minecraft.entity.player.EntityPlayerMP;

import org.dimdev.dimdoors.api.event.LimboDeathEvent;
import org.dimdev.dimdoors.api.event.LimboRespawnEvent;
import org.fentanylsolutions.uraltezauber.common.item.AmuletResurrection;
import org.fentanylsolutions.uraltezauber.common.spell.Resurrection;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Keeps the Amulet of the Immortal's death screen where Dimensional Doors would take the dead to Limbo: Limbo waits
 * until the player turns resurrection down by respawning, and a resurrection skips it.
 */
public final class DimDoorsLimboCompat {

    @SubscribeEvent
    public void limboDeath(LimboDeathEvent event) {
        if (event.entityPlayer instanceof EntityPlayerMP player && AmuletResurrection.canResurrectSelf(player))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public void limboRespawn(LimboRespawnEvent event) {
        if (Resurrection.isReviving(event.entityPlayer)) event.setCanceled(true);
    }
}
