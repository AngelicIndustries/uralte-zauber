package org.fentanylsolutions.uraltezauber.api.spell.casting;

/**
 * Executable implementation shared by every spell definition which references
 * the behavior's registry ID.
 */
@FunctionalInterface
public interface SpellBehavior {

    /**
     * Returns whether this behavior supports the supplied kind of origin.
     *
     * <p>
     * Existing and simple add-on behaviors are entity-only by default. A
     * behavior must opt into positional casting explicitly, preventing an
     * unsupported dispenser cast from reaching code which assumes a non-null
     * caster.
     * </p>
     */
    default boolean supportsOrigin(SpellCastOrigin origin) {
        return origin.hasCaster();
    }

    /**
     * Returns whether this behavior supports the supplied origin when invoked
     * by the given source.
     *
     * <p>
     * This source-aware hook lets behaviors distinguish otherwise identical
     * entity or positional origins. Existing add-on behaviors retain their
     * previous behavior through the origin-only default.
     * </p>
     */
    default boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return supportsOrigin(origin);
    }

    /**
     * Performs an already-authorized server-side cast.
     *
     * @return {@code true} when the cast produced its intended effect
     */
    boolean cast(SpellCastContext context);
}
