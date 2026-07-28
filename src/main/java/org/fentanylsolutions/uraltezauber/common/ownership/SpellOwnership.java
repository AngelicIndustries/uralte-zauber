package org.fentanylsolutions.uraltezauber.common.ownership;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.IEntityOwnable;

import org.fentanylsolutions.uraltezauber.api.ownership.ISpellOwned;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;

public final class SpellOwnership {

    private static final int MAX_OWNER_DEPTH = 16;

    public static OwnerIdentity resolve(Entity entity) {
        if (entity == null) {
            throw new IllegalArgumentException("Cannot resolve a null spell owner");
        }

        Entity current = entity;
        Set<Entity> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        for (int depth = 0; depth < MAX_OWNER_DEPTH && visited.add(current); depth++) {
            if (current instanceof ISpellOwned owned) {
                UUID ownerId = owned.getSpellOwnerId();
                Entity loadedOwner = owned.getSpellOwnerEntity();
                if (loadedOwner == null) {
                    return OwnerIdentity.of(ownerId);
                }
                if (!ownerId.equals(loadedOwner.getUniqueID())) {
                    throw new IllegalStateException("Spell owner ID does not match the loaded owner entity");
                }
                current = loadedOwner;
                continue;
            }
            if (current instanceof IEntityOwnable ownable) {
                Entity loadedOwner = ownable.getOwner();
                if (loadedOwner != null) {
                    current = loadedOwner;
                    continue;
                }
            }
            return OwnerIdentity.of(current);
        }
        throw new IllegalStateException("Spell owner chain is cyclic or exceeds " + MAX_OWNER_DEPTH + " entities");
    }

    private SpellOwnership() {}
}
