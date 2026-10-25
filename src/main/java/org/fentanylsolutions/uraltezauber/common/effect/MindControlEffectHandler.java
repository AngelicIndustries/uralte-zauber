package org.fentanylsolutions.uraltezauber.common.effect;

import java.util.List;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.INpc;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;
import net.minecraftforge.event.entity.living.LivingSetAttackTargetEvent;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.entity.EntityConfigMatcher;
import org.fentanylsolutions.uraltezauber.common.ownership.SpellOwnership;
import org.fentanylsolutions.uraltezauber.common.ownership.SpellRelations;
import org.fentanylsolutions.uraltezauber.common.protection.SpellProtections;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Persistent controller tracking and allegiance-rewriting AI for Mind Control. */
public final class MindControlEffectHandler {

    public static final MindControlEffectHandler INSTANCE = new MindControlEffectHandler();

    static final String DATA_KEY = "controllingEntity";
    private static final String CONTROLLER_MOST_KEY = "most";
    private static final String CONTROLLER_LEAST_KEY = "least";
    private static final int TARGET_REFRESH_INTERVAL = 50;

    @SubscribeEvent
    public void onLivingSetAttackTarget(LivingSetAttackTargetEvent event) {
        if (event.target == null || event.entityLiving.worldObj.isRemote
            || !(event.entityLiving instanceof EntityLiving controlled)
            || !isControlled(controlled)) {
            return;
        }
        EntityLivingBase controller = findController(controlled);
        if (controller == null || !isValidEnemy(controlled, controller, event.target)) {
            acquireTargetOrClear(controlled, controller);
        }
    }

    @SubscribeEvent
    public void onLivingUpdate(LivingUpdateEvent event) {
        if (event.entityLiving.worldObj.isRemote || !(event.entityLiving instanceof EntityLiving controlled)) {
            return;
        }
        if (!isControlled(controlled)) {
            if (getControllerId(controlled) != null) {
                stopControlling(controlled);
            }
            return;
        }
        if (!canControl(controlled)) {
            controlled.removePotionEffect(ModPotions.mindControl.id);
            return;
        }

        EntityLivingBase controller = findController(controlled);
        if (controller == null) {
            clearCombatState(controlled);
            return;
        }

        if (hasInvalidCombatTarget(controlled, controller)
            || !hasLivingCombatTarget(controlled) && controlled.ticksExisted % TARGET_REFRESH_INTERVAL == 0) {
            acquireTargetOrClear(controlled, controller);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onLivingAttack(LivingAttackEvent event) {
        if (event.entityLiving.worldObj.isRemote || event.source == null
            || !(event.source.getEntity() instanceof EntityLiving controlled)
            || !isControlled(controlled)) {
            return;
        }
        EntityLivingBase controller = findController(controlled);
        if (controller != null && !isValidEnemy(controlled, controller, event.entityLiving)) {
            event.setCanceled(true);
            acquireTargetOrClear(controlled, controller);
        }
    }

    /** Returns whether this mob is an eligible target for the spell. */
    public static boolean canControl(Entity target) {
        return target instanceof EntityLiving && !(target instanceof IBossDisplayData)
            && !(target instanceof INpc)
            && !EntityConfigMatcher.matches(target, GameplayConfig.mindControlTargetBlacklist);
    }

    public static boolean isControlled(EntityLivingBase target) {
        return target != null && ModPotions.mindControl != null && target.isPotionActive(ModPotions.mindControl);
    }

    public static void setController(EntityLiving target, UUID controllerId) {
        if (target == null || controllerId == null) {
            throw new IllegalArgumentException("Mind Control target and controller ID must not be null");
        }
        NBTTagCompound controller = new NBTTagCompound();
        controller.setLong(CONTROLLER_MOST_KEY, controllerId.getMostSignificantBits());
        controller.setLong(CONTROLLER_LEAST_KEY, controllerId.getLeastSignificantBits());
        target.getEntityData()
            .setTag(DATA_KEY, controller);
    }

    public static UUID getControllerId(EntityLivingBase target) {
        if (target == null) {
            return null;
        }
        NBTTagCompound data = target.getEntityData();
        if (!data.hasKey(DATA_KEY, 10)) {
            return null;
        }
        NBTTagCompound controller = data.getCompoundTag(DATA_KEY);
        if (!controller.hasKey(CONTROLLER_MOST_KEY, 4) || !controller.hasKey(CONTROLLER_LEAST_KEY, 4)) {
            return null;
        }
        return new UUID(controller.getLong(CONTROLLER_MOST_KEY), controller.getLong(CONTROLLER_LEAST_KEY));
    }

    /** Resolves the controller for alliance checks, retaining a UUID-only identity while unloaded. */
    public static OwnerIdentity getControllerIdentity(EntityLivingBase target) {
        if (!isControlled(target)) {
            return null;
        }
        UUID controllerId = getControllerId(target);
        if (controllerId == null) {
            return null;
        }
        EntityLivingBase controller = findLoadedLiving(target.worldObj, controllerId);
        return controller == null ? OwnerIdentity.of(controllerId) : SpellOwnership.resolve(controller);
    }

    public static boolean acquireTargetOrClear(EntityLiving controlled) {
        return acquireTargetOrClear(controlled, findController(controlled));
    }

    /** Allow native melee tasks to pursue a controlled mob's enemy outside their usual target class. */
    public static boolean canUseNativeMeleeTarget(EntityLiving controlled) {
        if (controlled.worldObj == null || controlled.worldObj.isRemote || !isControlled(controlled)) return false;
        EntityLivingBase controller = findController(controlled);
        return controller != null && isValidEnemy(controlled, controller, controlled.getAttackTarget());
    }

    public static void stopControlling(EntityLiving controlled) {
        if (controlled == null) {
            return;
        }
        clearCombatState(controlled);
        controlled.getEntityData()
            .removeTag(DATA_KEY);
    }

    static boolean acquireTargetOrClear(EntityLiving controlled, EntityLivingBase controller) {
        if (controller != null && findMindControlTarget(controlled, controller)) {
            return true;
        }
        clearCombatState(controlled);
        return false;
    }

    @SuppressWarnings("unchecked")
    static boolean findMindControlTarget(EntityLiving controlled, EntityLivingBase controller) {
        IAttributeInstance followRange = controlled.getEntityAttribute(SharedMonsterAttributes.followRange);
        double range = followRange == null ? 16 : followRange.getAttributeValue();
        if (!(range > 0) || !Double.isFinite(range)) {
            return false;
        }
        AxisAlignedBB area = controlled.boundingBox.expand(range, range, range);
        List<EntityLivingBase> candidates = controlled.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, area);
        EntityLivingBase nearest = nearestValidTarget(controlled, controller, candidates, range);
        if (nearest == null) {
            return false;
        }
        setCombatTarget(controlled, nearest);
        return true;
    }

    static EntityLivingBase nearestValidTarget(EntityLiving controlled, EntityLivingBase controller,
        Iterable<? extends EntityLivingBase> candidates, double range) {
        double maximumDistance = range * range;
        EntityLivingBase nearest = null;
        double nearestDistance = maximumDistance;
        for (EntityLivingBase candidate : candidates) {
            double distance = controlled.getDistanceSqToEntity(candidate);
            if (distance <= nearestDistance && isValidEnemy(controlled, controller, candidate)) {
                nearest = candidate;
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    static boolean isValidEnemy(EntityLiving controlled, EntityLivingBase controller, EntityLivingBase candidate) {
        if (candidate == null || candidate == controlled
            || candidate == controlled.ridingEntity
            || candidate == controlled.riddenByEntity
            || !candidate.isEntityAlive()
            || candidate instanceof FakePlayer
            || candidate instanceof EntityPlayer player && player.capabilities.disableDamage) {
            return false;
        }
        if (controller instanceof EntityPlayer controllerPlayer && candidate instanceof EntityPlayer targetPlayer
            && !controllerPlayer.canAttackPlayer(targetPlayer)) {
            return false;
        }
        OwnerIdentity controllerIdentity = SpellOwnership.resolve(controller);
        return !SpellRelations.isAllied(controllerIdentity, SpellOwnership.resolve(candidate))
            && SpellProtections.canDamage(controllerIdentity, candidate);
    }

    static void setCombatTarget(EntityLiving controlled, EntityLivingBase target) {
        controlled.setRevengeTarget(null);
        controlled.setAttackTarget(target);
        if (controlled instanceof EntityCreature creature) {
            creature.setTarget(target);
        }
    }

    static void clearCombatState(EntityLiving controlled) {
        MindTrickEffectHandler.clearTargets(controlled);
        if (controlled.getAITarget() != null) {
            controlled.setRevengeTarget(null);
        }
    }

    private static boolean hasInvalidCombatTarget(EntityLiving controlled, EntityLivingBase controller) {
        EntityLivingBase taskTarget = controlled.getAttackTarget();
        if (taskTarget != null && !isValidEnemy(controlled, controller, taskTarget)) {
            return true;
        }
        EntityLivingBase revengeTarget = controlled.getAITarget();
        if (revengeTarget != null && !isValidEnemy(controlled, controller, revengeTarget)) {
            return true;
        }
        if (controlled instanceof EntityCreature creature) {
            Entity legacyTarget = creature.getEntityToAttack();
            return legacyTarget != null && (!(legacyTarget instanceof EntityLivingBase living)
                || !isValidEnemy(controlled, controller, living));
        }
        return false;
    }

    private static boolean hasLivingCombatTarget(EntityLiving controlled) {
        if (controlled.getAttackTarget() != null && controlled.getAttackTarget()
            .isEntityAlive()) {
            return true;
        }
        return controlled instanceof EntityCreature creature
            && creature.getEntityToAttack() instanceof EntityLivingBase living
            && living.isEntityAlive();
    }

    private static EntityLivingBase findController(EntityLiving controlled) {
        UUID controllerId = getControllerId(controlled);
        return controllerId == null ? null : findLoadedLiving(controlled.worldObj, controllerId);
    }

    @SuppressWarnings("unchecked")
    private static EntityLivingBase findLoadedLiving(World world, UUID id) {
        if (world == null || id == null) {
            return null;
        }
        Entity player = world.func_152378_a(id);
        if (player instanceof EntityLivingBase living && !living.isDead) {
            return living;
        }
        for (Object loaded : world.loadedEntityList) {
            if (loaded instanceof EntityLivingBase living && !living.isDead && id.equals(living.getUniqueID())) {
                return living;
            }
        }
        return null;
    }

    private MindControlEffectHandler() {}
}
