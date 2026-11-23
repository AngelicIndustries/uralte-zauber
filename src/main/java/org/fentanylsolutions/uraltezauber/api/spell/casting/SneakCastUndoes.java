package org.fentanylsolutions.uraltezauber.api.spell.casting;

/**
 * A spell whose sneaking cast undoes what it made, such as a conjured sword or a spectral door. A channelled one
 * undoes it for nothing, wherever the caster looks.
 */
public interface SneakCastUndoes {

    /** Undoes what the caster made with this spell, as the cast is aimed; returns whether anything was undone. */
    boolean undo(SpellCastContext context);

    /** Whether a sneaking cast that finds nothing to undo goes on as an ordinary one. */
    default boolean castsWhenNothingIsUndone() {
        return true;
    }
}
