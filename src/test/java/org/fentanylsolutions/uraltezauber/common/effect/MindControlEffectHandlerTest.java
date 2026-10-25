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
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.config.GameplayConfig;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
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

    @Test
    public void nativeMeleeAcceptsControlledEnemiesButNotAlliesOrExpiredControl() {
        int id = freePotionSlot();
        var previous = ModPotions.mindControl;
        try {
            ModPotions.mindControl = new PotionMindControl(id);
            var world = new SpellTestWorld();
            var controller = new EntityZombie(world);
            world.loadedEntityList.add(controller);
            var controlled = new TargetHoldingZombie(world);
            var enemy = new TargetHoldingZombie(world);
            MindControlEffectHandler.setCombatTarget(controlled, enemy);
            assertFalse(MindControlEffectHandler.canUseNativeMeleeTarget(controlled));

            // This is the same controller/effect sequence used by both the spell and the ring.
            MindControlEffectHandler.setController(controlled, controller.getUniqueID());
            controlled.addPotionEffect(new PotionEffect(id, 100, 0));
            assertTrue(MindControlEffectHandler.canUseNativeMeleeTarget(controlled));
            var saved = new NBTTagCompound();
            controlled.writeToNBT(saved);
            var reloaded = new TargetHoldingZombie(world);
            reloaded.readFromNBT(saved);
            MindControlEffectHandler.setCombatTarget(reloaded, enemy);
            assertTrue(MindControlEffectHandler.canUseNativeMeleeTarget(reloaded));

            MindControlEffectHandler.setCombatTarget(controlled, controller);
            assertFalse(MindControlEffectHandler.canUseNativeMeleeTarget(controlled));
            MindControlEffectHandler.setCombatTarget(controlled, enemy);
            MindControlEffectHandler.setController(enemy, controller.getUniqueID());
            enemy.addPotionEffect(new PotionEffect(id, 100, 0));
            assertFalse(MindControlEffectHandler.canUseNativeMeleeTarget(controlled));
            enemy.removePotionEffect(id);
            assertTrue(MindControlEffectHandler.canUseNativeMeleeTarget(controlled));

            world.loadedEntityList.remove(controller);
            assertFalse(MindControlEffectHandler.canUseNativeMeleeTarget(controlled));
            world.loadedEntityList.add(controller);
            controlled.removePotionEffect(id);
            assertFalse(MindControlEffectHandler.canUseNativeMeleeTarget(controlled));
            assertNull(MindControlEffectHandler.getControllerId(controlled));
        } finally {
            ModPotions.mindControl = previous;
            Potion.potionTypes[id] = null;
        }
    }

    private static int freePotionSlot() {
        for (int id = 24; id < Potion.potionTypes.length; id++) if (Potion.potionTypes[id] == null) return id;
        throw new AssertionError("No potion slot");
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
            this(null);
        }

        private TargetHoldingZombie(World world) {
            super(world);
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
