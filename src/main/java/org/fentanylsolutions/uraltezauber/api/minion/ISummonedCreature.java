package org.fentanylsolutions.uraltezauber.api.minion;

import net.minecraft.entity.EntityLivingBase;

import org.fentanylsolutions.uraltezauber.api.ownership.ISpellOwned;

/**
 * Common contract for temporary creatures created by spells.
 *
 * <p>
 * Implementations retain only their owner's UUID and entity-local lifetime.
 * They must not add bookkeeping to the owner's persistent data.
 * </p>
 */
public interface ISummonedCreature extends ISpellOwned {

    /**
     * Returns the loaded summoner, or {@code null} while it is unavailable.
     */
    EntityLivingBase getSummoner();

    /**
     * Returns the remaining lifetime in ticks. Zero denotes no time limit.
     */
    int getRemainingLifetimeTicks();

    /**
     * Returns whether this creature may deliberately attack the target.
     */
    boolean isValidMinionTarget(EntityLivingBase target);
}
