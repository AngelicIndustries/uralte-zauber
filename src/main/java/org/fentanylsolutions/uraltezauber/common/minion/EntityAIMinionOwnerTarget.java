package org.fentanylsolutions.uraltezauber.common.minion;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAITarget;

import org.fentanylsolutions.uraltezauber.api.minion.ISummonedCreature;

/**
 * Mirrors tameable owner-defence tasks without requiring a vanilla tameable
 * superclass.
 */
public final class EntityAIMinionOwnerTarget extends EntityAITarget {

    private final ISummonedCreature minion;
    private final boolean targetAttackedByOwner;
    private EntityLivingBase target;
    private int observedTimestamp;

    public <T extends EntityCreature & ISummonedCreature> EntityAIMinionOwnerTarget(T creature,
        boolean targetAttackedByOwner) {
        super(creature, false);
        minion = creature;
        this.targetAttackedByOwner = targetAttackedByOwner;
        setMutexBits(1);
    }

    @Override
    public boolean shouldExecute() {
        EntityLivingBase owner = minion.getSummoner();
        if (owner == null) {
            return false;
        }
        int timestamp = targetAttackedByOwner ? owner.getLastAttackerTime() : owner.func_142015_aE();
        EntityLivingBase candidate = targetAttackedByOwner ? owner.getLastAttacker() : owner.getAITarget();
        if (timestamp == observedTimestamp || candidate == null || !minion.isValidMinionTarget(candidate)) {
            return false;
        }
        target = candidate;
        return isSuitableTarget(candidate, false);
    }

    @Override
    public void startExecuting() {
        taskOwner.setAttackTarget(target);
        EntityLivingBase owner = minion.getSummoner();
        if (owner != null) {
            observedTimestamp = targetAttackedByOwner ? owner.getLastAttackerTime() : owner.func_142015_aE();
        }
        super.startExecuting();
    }
}
