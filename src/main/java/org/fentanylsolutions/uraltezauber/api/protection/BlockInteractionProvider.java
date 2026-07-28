package org.fentanylsolutions.uraltezauber.api.protection;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

/**
 * Add-on hook for claim and permission systems which govern interaction with
 * Uralte Zauber blocks. Returning {@code false} vetoes the interaction.
 */
@FunctionalInterface
public interface BlockInteractionProvider {

    boolean canInteract(EntityPlayer player, World world, int x, int y, int z);
}
