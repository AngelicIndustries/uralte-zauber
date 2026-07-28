package org.fentanylsolutions.uraltezauber.api.spell.casting;

/**
 * Executable implementation shared by every spell definition which references
 * the behavior's registry ID.
 */
@FunctionalInterface
public interface SpellBehavior {

    /**
     * Performs an already-authorized server-side cast.
     *
     * @return {@code true} when the cast produced its intended effect
     */
    boolean cast(SpellCastContext context);
}
