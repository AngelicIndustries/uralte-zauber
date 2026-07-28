package org.fentanylsolutions.uraltezauber.api.spell.modifier;

import java.util.Objects;

import net.minecraft.util.ResourceLocation;

/**
 * Stable identifier for one multiplicative spell modifier channel.
 *
 * <p>
 * Keys compare by identifier so add-ons can exchange modifiers without
 * depending on Uralte Zauber implementation classes.
 * </p>
 */
public final class SpellModifierKey {

    private final ResourceLocation id;

    public SpellModifierKey(ResourceLocation id) {
        this.id = Objects.requireNonNull(id, "id");
    }

    public ResourceLocation getId() {
        return id;
    }

    @Override
    public boolean equals(Object object) {
        return object == this || object instanceof SpellModifierKey other && id.equals(other.id);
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
