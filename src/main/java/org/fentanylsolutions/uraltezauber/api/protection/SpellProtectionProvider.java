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

    /**
     * Whether a spell may forcibly move the target. By default, movement uses
     * the same claim and permission decision as damage so existing protection
     * integrations remain safe without requiring an update.
     */
    default boolean canMove(OwnerIdentity owner, Entity target) {
        return canDamage(owner, target);
    }

    boolean canEditBlock(OwnerIdentity owner, World world, int x, int y, int z);
}
