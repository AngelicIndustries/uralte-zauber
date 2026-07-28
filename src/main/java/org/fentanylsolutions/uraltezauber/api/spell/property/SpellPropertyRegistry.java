package org.fentanylsolutions.uraltezauber.api.spell.property;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.util.ResourceLocation;

public final class SpellPropertyRegistry {

    private final Map<ResourceLocation, SpellPropertyKey<?>> entries = new LinkedHashMap<>();
    private boolean frozen;

    public <T> SpellPropertyKey<T> register(SpellPropertyKey<T> key) {
        if (frozen) {
            throw new IllegalStateException("Spell property registry is frozen");
        }
        SpellPropertyKey<?> previous = entries.putIfAbsent(key.getId(), key);
        if (previous != null) {
            throw new IllegalArgumentException("Duplicate spell property ID: " + key.getId());
        }
        return key;
    }

    public SpellPropertyKey<?> get(ResourceLocation id) {
        return entries.get(id);
    }

    public SpellPropertyKey<?> require(ResourceLocation id) {
        SpellPropertyKey<?> key = get(id);
        if (key == null) {
            throw new IllegalArgumentException("Unknown spell property ID: " + id);
        }
        return key;
    }

    public Collection<SpellPropertyKey<?>> values() {
        return Collections.unmodifiableCollection(entries.values());
    }

    public void freeze() {
        frozen = true;
    }

    public boolean isFrozen() {
        return frozen;
    }
}
