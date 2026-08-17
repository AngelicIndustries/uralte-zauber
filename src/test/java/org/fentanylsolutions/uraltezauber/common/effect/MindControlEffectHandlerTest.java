package org.fentanylsolutions.uraltezauber.common.effect;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.config.GameplayConfig;
import org.junit.Test;

public class MindControlEffectHandlerTest {

    @Test
    public void controllerIdentitySurvivesEntityNbtAndCleansUpCompletely() {
        EntityZombie creature = new EntityZombie(null);
        UUID controllerId = UUID.randomUUID();

        MindControlEffectHandler.setController(creature, controllerId);
        NBTTagCompound saved = new NBTTagCompound();
        creature.writeToNBT(saved);
        EntityZombie reloaded = new EntityZombie(null);
        reloaded.readFromNBT(saved);

        assertEquals(controllerId, MindControlEffectHandler.getControllerId(reloaded));
        MindControlEffectHandler.stopControlling(reloaded);
        assertNull(MindControlEffectHandler.getControllerId(reloaded));
        assertFalse(
            reloaded.getEntityData()
                .hasKey(MindControlEffectHandler.DATA_KEY));
    }

    @Test
    public void rejectsNpcsBossesAndConfiguredEntityTypes() {
        String[] previous = GameplayConfig.mindControlTargetBlacklist;
        try {
            GameplayConfig.mindControlTargetBlacklist = new String[0];
            assertTrue(MindControlEffectHandler.canControl(new EntityZombie(null)));
            assertFalse(MindControlEffectHandler.canControl(new EntityVillager(null)));
            assertFalse(MindControlEffectHandler.canControl(new BossZombie()));

            GameplayConfig.mindControlTargetBlacklist = new String[] { "Zombie" };
            assertFalse(MindControlEffectHandler.canControl(new EntityZombie(null)));
        } finally {
            GameplayConfig.mindControlTargetBlacklist = previous;
        }
    }

    @Test
    public void selectsNearestEnemyButNeverTheController() {
        EntityZombie controlled = zombieAt(0);
        EntityZombie controller = zombieAt(1);
        EntityZombie nearestEnemy = zombieAt(2);
        EntityZombie fartherEnemy = zombieAt(5);

        EntityLivingBase selected = MindControlEffectHandler
            .nearestValidTarget(controlled, controller, Arrays.asList(controller, fartherEnemy, nearestEnemy), 8);

        assertSame(nearestEnemy, selected);
    }

    @Test
    public void writesTaskAndLegacyTargetsAndClearsRevengeState() {
        TargetHoldingZombie controlled = new TargetHoldingZombie();
        EntityZombie oldTarget = new EntityZombie((World) null);
        EntityZombie newTarget = new EntityZombie((World) null);
        controlled.setRevengeTarget(oldTarget);

        MindControlEffectHandler.setCombatTarget(controlled, newTarget);

        assertNull(controlled.getAITarget());
        assertSame(newTarget, controlled.getAttackTarget());
        assertSame(newTarget, controlled.getEntityToAttack());
    }

    private static EntityZombie zombieAt(double x) {
        EntityZombie zombie = new EntityZombie(null);
        zombie.setPosition(x, 0, 0);
        return zombie;
    }

    private static final class BossZombie extends EntityZombie implements IBossDisplayData {

        private BossZombie() {
            super(null);
        }
    }

    private static final class TargetHoldingZombie extends EntityZombie {

        private EntityLivingBase taskTarget;
        private EntityLivingBase revengeTarget;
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
        public EntityLivingBase getAITarget() {
            return revengeTarget;
        }

        @Override
        public void setRevengeTarget(EntityLivingBase target) {
            revengeTarget = target;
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
