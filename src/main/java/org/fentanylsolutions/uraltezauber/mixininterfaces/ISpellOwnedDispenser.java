package org.fentanylsolutions.uraltezauber.mixininterfaces;

import java.util.UUID;

/**
 * Internal bridge which persists the player responsible for a vanilla
 * dispenser's spell casts.
 */
public interface ISpellOwnedDispenser {

    UUID uraltezauber$getSpellOwnerId();

    void uraltezauber$setSpellOwnerId(UUID ownerId);
}
