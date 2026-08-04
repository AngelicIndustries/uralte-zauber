package org.fentanylsolutions.uraltezauber.api.minion;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.ownership.ISpellOwned;

/**
 * Common contract for creatures created by summoning spells.
 *
 * <p>
 * Implementations retain only their owner's UUID and entity-local lifetime. A
 * bounded owner-side reference for a unique permanent companion is also
 * permitted; implementations must not accumulate summon histories in player
 * data.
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
