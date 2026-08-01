package org.fentanylsolutions.uraltezauber.api.minion;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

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
     * Returns the stable ID of the spell which summons this creature. The
     * owner may sneak-interact with that spell selected to dismiss it.
     */
    ResourceLocation getSummoningSpellId();

    /**
     * Immediately removes this creature using its ordinary disappearance
     * behavior. Implementations may override this to add an appropriate sound.
     */
    default void dismiss() {
        if (!(this instanceof Entity entity)) {
            throw new IllegalStateException("Summoned creatures must be entities");
        }
        entity.setDead();
    }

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
