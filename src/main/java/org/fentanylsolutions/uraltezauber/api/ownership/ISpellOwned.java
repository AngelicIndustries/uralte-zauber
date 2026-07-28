package org.fentanylsolutions.uraltezauber.api.ownership;

import java.util.UUID;

import net.minecraft.entity.Entity;

/**
 * Implemented by spell-created entities which retain another entity as their
 * logical owner.
 */
public interface ISpellOwned {

    UUID getSpellOwnerId();

    /**
     * Returns the loaded owner entity, or {@code null} when it is unavailable.
     */
    Entity getSpellOwnerEntity();
}
