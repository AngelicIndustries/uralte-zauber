package org.fentanylsolutions.uraltezauber.api.spell.casting;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import net.minecraft.util.ResourceLocation;

public final class SpellBehaviorRegistry {

    private final Map<ResourceLocation, SpellBehavior> behaviors = new LinkedHashMap<>();
    private boolean frozen;

    public synchronized void register(ResourceLocation id, SpellBehavior behavior) {
        if (frozen) {
            throw new IllegalStateException("Spell behavior registry is frozen");
        }
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(behavior, "behavior");
        if (behaviors.putIfAbsent(id, behavior) != null) {
            throw new IllegalArgumentException("Duplicate spell behavior: " + id);
        }
    }

    public synchronized SpellBehavior get(ResourceLocation id) {
        return behaviors.get(Objects.requireNonNull(id, "id"));
    }

    public synchronized void freeze() {
        frozen = true;
    }

    public synchronized boolean isFrozen() {
        return frozen;
    }
}
