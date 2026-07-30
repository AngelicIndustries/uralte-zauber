package org.fentanylsolutions.uraltezauber.common.effect;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

import org.junit.Test;

public class MindTrickEffectHandlerTest {

    @Test
    public void clearsTaskAndLegacyCreatureTargets() {
        TargetHoldingZombie affected = new TargetHoldingZombie();
        EntityZombie target = new EntityZombie((World) null);
        affected.setAttackTarget(target);
        affected.setTarget(target);

        assertSame(target, affected.getAttackTarget());
        assertSame(target, affected.getEntityToAttack());

        MindTrickEffectHandler.clearTargets(affected);

        assertNull(affected.getAttackTarget());
        assertNull(affected.getEntityToAttack());
    }

    @Test
    public void onlyLivingAttackersDispelTheEffect() {
        EntityZombie attacker = new EntityZombie((World) null);

        assertTrue(MindTrickEffectHandler.shouldDispel(DamageSource.causeMobDamage(attacker)));
        assertFalse(MindTrickEffectHandler.shouldDispel(DamageSource.drown));
        assertFalse(MindTrickEffectHandler.shouldDispel(null));
    }

    private static final class TargetHoldingZombie extends EntityZombie {

        private EntityLivingBase taskTarget;
        private Entity legacyTarget;

        private TargetHoldingZombie() {
            super(null);
        }

        @Override
        public EntityLivingBase getAttackTarget() {
            return taskTarget;
        }

        @Override
        public void setAttackTarget(EntityLivingBase target) {
            taskTarget = target;
        }

        @Override
        public Entity getEntityToAttack() {
            return legacyTarget;
        }

        @Override
        public void setTarget(Entity target) {
            legacyTarget = target;
        }
    }
}
