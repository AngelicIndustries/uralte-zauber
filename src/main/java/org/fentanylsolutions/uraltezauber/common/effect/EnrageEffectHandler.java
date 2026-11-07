package org.fentanylsolutions.uraltezauber.common.effect;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.monster.IMob;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.protection.SpellMovement;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import industries.angelic.angellib.AngelLib;

/** Temporary passive-mob pursuit; AngelLib supplies their otherwise missing melee damage. */
public final class EnrageEffectHandler {

    public static final EnrageEffectHandler INSTANCE = new EnrageEffectHandler();
    // Server-only weak keys; values must not retain their entity keys.
    private static final Map<EntityCreature, Boolean> ACTIVE = Collections.synchronizedMap(new WeakHashMap<>());
    private static final int TASK_LIFETIME = 200;

    public static void enrage(EntityLiving mob, EntityLivingBase target) {
        if (mob == null || target == null || mob.worldObj.isRemote) return;
        mob.setRevengeTarget(target);
        // Hostiles retain native combat AI. Passive creatures need both pursuit and damage support.
        if (!(mob instanceof EntityCreature creature) || mob instanceof IMob
            || !SpellMovement.canMove(OwnerIdentity.of(target), mob)) return;
        var passiveClasses = AngelLib.varInstanceCommon.passiveMobsWhichCanInflictDamage;
        if (!passiveClasses.contains(mob.getClass())) passiveClasses.add(mob.getClass());
        EnrageAttackTask task = findTask(creature);
        if (task == null) {
            task = new EnrageAttackTask(creature);
            // Override panic/temptation, but allow swimming's independent jump mutex.
            mob.tasks.addTask(0, task);
        }
        task.expiresAt = mob.ticksExisted + TASK_LIFETIME;
        task.target = target;
        mob.setAttackTarget(target);
        ACTIVE.put(creature, Boolean.TRUE);
    }

    @SubscribeEvent
    public void onLivingUpdate(LivingUpdateEvent event) {
        if (event.entityLiving.worldObj.isRemote || !(event.entityLiving instanceof EntityCreature mob)
            || !ACTIVE.containsKey(mob)) return;
        EnrageAttackTask task = findTask(mob);
        if (task == null || !task.valid()) {
            ACTIVE.remove(mob);
            if (task == null) return;
            mob.tasks.removeTask(task);
            if (mob.getAttackTarget() == task.target) mob.setAttackTarget(null);
            if (mob.getAITarget() == task.target) mob.setRevengeTarget(null);
        }
    }

    private static EnrageAttackTask findTask(EntityCreature mob) {
        for (Object object : mob.tasks.taskEntries) {
            var entry = (EntityAITasks.EntityAITaskEntry) object;
            if (entry.action instanceof EnrageAttackTask task) return task;
        }
        return null;
    }

    private static final class EnrageAttackTask extends EntityAIBase {

        private final EntityCreature mob;
        private EntityLivingBase target;
        private int expiresAt, nextAttack, nextPath;

        private EnrageAttackTask(EntityCreature mob) {
            this.mob = mob;
            setMutexBits(3);
        }

        private boolean valid() {
            return target != null && target.isEntityAlive()
                && mob.isEntityAlive()
                && mob.ticksExisted < expiresAt
                && mob.getAttackTarget() == target
                && mob.worldObj == target.worldObj
                && mob.getDistanceSqToEntity(target) <= 32 * 32
                && SpellDamage.canAffect(target, mob)
                && SpellMovement.canMove(OwnerIdentity.of(target), mob);
        }

        @Override
        public boolean shouldExecute() {
            return valid();
        }

        @Override
        public boolean continueExecuting() {
            return valid();
        }

        @Override
        public void updateTask() {
            if (!valid()) return;
            mob.getLookHelper()
                .setLookPositionWithEntity(target, 30, 30);
            if (mob.ticksExisted >= nextPath) {
                nextPath = mob.ticksExisted + 10;
                mob.getNavigator()
                    .tryMoveToEntityLiving(target, 1);
            }
            double reach = mob.width * 2 * mob.width * 2 + target.width;
            if (mob.ticksExisted >= nextAttack
                && mob.getDistanceSq(target.posX, target.boundingBox.minY, target.posZ) <= reach
                && mob.getEntitySenses()
                    .canSee(target)) {
                nextAttack = mob.ticksExisted + 20;
                mob.swingItem();
                mob.attackEntityAsMob(target);
            }
        }

        @Override
        public void resetTask() {
            mob.getNavigator()
                .clearPathEntity();
        }
    }

    private EnrageEffectHandler() {}
}
