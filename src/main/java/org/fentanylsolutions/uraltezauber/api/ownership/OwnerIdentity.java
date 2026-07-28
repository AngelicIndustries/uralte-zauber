package org.fentanylsolutions.uraltezauber.api.ownership;

import java.util.Objects;
import java.util.UUID;

import net.minecraft.entity.Entity;

/**
 * Persistent owner identity with an optional loaded entity reference.
 */
public final class OwnerIdentity {

    private final UUID id;
    private final Entity entity;

    private OwnerIdentity(UUID id, Entity entity) {
        this.id = Objects.requireNonNull(id, "id");
        this.entity = entity;
    }

    public static OwnerIdentity of(UUID id) {
        return new OwnerIdentity(id, null);
    }

    public static OwnerIdentity of(Entity entity) {
        Objects.requireNonNull(entity, "entity");
        return new OwnerIdentity(entity.getUniqueID(), entity);
    }

    public static OwnerIdentity of(UUID id, Entity entity) {
        if (entity != null && !Objects.requireNonNull(id, "id")
            .equals(entity.getUniqueID())) {
            throw new IllegalArgumentException("Owner ID does not match the loaded entity");
        }
        return new OwnerIdentity(id, entity);
    }

    public UUID getId() {
        return id;
    }

    public Entity getEntity() {
        return entity;
    }

    @Override
    public boolean equals(Object object) {
        return object == this || object instanceof OwnerIdentity other && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return id.toString();
    }
}
