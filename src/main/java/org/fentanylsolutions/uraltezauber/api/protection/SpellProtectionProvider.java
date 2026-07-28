package org.fentanylsolutions.uraltezauber.api.protection;

import net.minecraft.entity.Entity;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;

/**
 * Add-on hook for claim and permission systems. Returning {@code false} vetoes
 * the requested spell action.
 */
public interface SpellProtectionProvider {

    boolean canDamage(OwnerIdentity owner, Entity target);

    boolean canEditBlock(OwnerIdentity owner, World world, int x, int y, int z);
}
