package org.fentanylsolutions.uraltezauber.common.effect;

import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;
import net.minecraftforge.event.entity.living.LivingSetAttackTargetEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Server-side source tracking and escape AI for the Fear effect. */
public final class FearEffectHandler {

    public static final FearEffectHandler INSTANCE = new FearEffectHandler();

    static final String DATA_KEY = "uralteZauberFear";
    private static final String CASTER_MOST_KEY = "casterMost";
    private static final String CASTER_LEAST_KEY = "casterLeast";
    private static final int PATH_REFRESH_INTERVAL = 50;
    private static final double BASE_AVOID_DISTANCE = 16;
    private static final double AVOID_DISTANCE_PER_LEVEL = 4;
    private static final double ESCAPE_SPEED = 1.25;

    @SubscribeEvent
    public void onLivingSetAttackTarget(LivingSetAttackTargetEvent event) {
        if (event.target != null && !event.entityLiving.worldObj.isRemote
            && event.entityLiving instanceof EntityCreature creature
            && creature.isPotionActive(ModPotions.fear)) {
            MindTrickEffectHandler.clearTargets(creature);
        }
    }

    @SubscribeEvent
    public void onLivingUpdate(LivingUpdateEvent event) {
        if (event.entityLiving.worldObj.isRemote || !(event.entityLiving instanceof EntityCreature creature)) {
            return;
        }
        if (!creature.isPotionActive(ModPotions.fear)) {
            clearSource(creature);
            return;
        }

        // The 1.12 target-change event is not sufficient for every legacy AI
        // task, so clear both target systems while Fear is active.
        MindTrickEffectHandler.clearTargets(creature);
        if (creature.ticksExisted % PATH_REFRESH_INTERVAL != 0) {
            return;
        }

        UUID sourceId = getSource(creature);
        EntityLivingBase source = sourceId == null ? null : findLoadedLiving(creature.worldObj, sourceId);
        if (source == null) {
            return;
        }
        PotionEffect fear = creature.getActivePotionEffect(ModPotions.fear);
        runAway(creature, source, avoidanceDistance(fear == null ? 0 : fear.getAmplifier()));
    }

    public static void setSource(EntityLivingBase target, UUID casterId) {
        if (target == null || casterId == null) {
            throw new IllegalArgumentException("Fear target and caster ID must not be null");
        }
        NBTTagCompound fear = new NBTTagCompound();
        fear.setLong(CASTER_MOST_KEY, casterId.getMostSignificantBits());
        fear.setLong(CASTER_LEAST_KEY, casterId.getLeastSignificantBits());
        target.getEntityData()
            .setTag(DATA_KEY, fear);
    }

    public static UUID getSource(EntityLivingBase target) {
        if (target == null) {
            return null;
        }
        NBTTagCompound data = target.getEntityData();
        if (!data.hasKey(DATA_KEY, 10)) {
            return null;
        }
        NBTTagCompound fear = data.getCompoundTag(DATA_KEY);
        if (!fear.hasKey(CASTER_MOST_KEY, 4) || !fear.hasKey(CASTER_LEAST_KEY, 4)) {
            return null;
        }
        return new UUID(fear.getLong(CASTER_MOST_KEY), fear.getLong(CASTER_LEAST_KEY));
    }

    public static void clearSource(EntityLivingBase target) {
        if (target != null) {
            target.getEntityData()
                .removeTag(DATA_KEY);
        }
    }

    static double avoidanceDistance(int amplifier) {
        return BASE_AVOID_DISTANCE + AVOID_DISTANCE_PER_LEVEL * Math.max(0, amplifier);
    }

    static boolean runAway(EntityCreature target, EntityLivingBase caster, double distance) {
        if (target == null || caster == null || distance <= 0 || target.getDistanceToEntity(caster) >= distance) {
            return false;
        }

        Vec3 destination = RandomPositionGenerator.findRandomTargetBlockAwayFrom(
            target,
            (int) distance,
            (int) (distance / 2),
            Vec3.createVectorHelper(caster.posX, caster.posY, caster.posZ));
        if (destination == null) {
            return false;
        }

        boolean replacePath = true;
        if (!target.getNavigator()
            .noPath()) {
            PathEntity path = target.getNavigator()
                .getPath();
            PathPoint endpoint = path == null ? null : path.getFinalPathPoint();
            if (endpoint != null) {
                replacePath = caster.getDistance(endpoint.xCoord, endpoint.yCoord, endpoint.zCoord) < distance;
            }
        }

        MindTrickEffectHandler.clearTargets(target);
        return replacePath && target.getNavigator()
            .tryMoveToXYZ(destination.xCoord, destination.yCoord, destination.zCoord, ESCAPE_SPEED);
    }

    @SuppressWarnings("unchecked")
    private static EntityLivingBase findLoadedLiving(World world, UUID id) {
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

    private FearEffectHandler() {}
}
