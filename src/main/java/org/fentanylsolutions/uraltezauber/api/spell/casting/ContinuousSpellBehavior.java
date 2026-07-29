package org.fentanylsolutions.uraltezauber.api.spell.casting;

/**
 * A spell behavior invoked once per tick while its casting item remains in use.
 */
public interface ContinuousSpellBehavior extends SpellBehavior {

    /**
     * Performs one already-authorized server-side casting tick.
     *
     * @return {@code true} while the continuous cast may continue
     */
    boolean castTick(ContinuousSpellCastContext context);

    /**
     * Called once after a continuous cast which produced at least one successful
     * tick ends.
     */
    default void finishCasting(ContinuousSpellCastContext context) {}

    /**
     * Command and future non-held sources may still invoke a single tick.
     */
    @Override
    default boolean cast(SpellCastContext context) {
        return castTick(
            new ContinuousSpellCastContext(context.getCaster(), context.getProfile(), context.getSource(), 0));
    }
}
