package org.fentanylsolutions.uraltezauber.common.spell;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.world.WorldEvent;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.entity.EntityMagicConstruct;
import org.fentanylsolutions.uraltezauber.common.entity.EntityTimeBubble;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.protection.SpellMovement;
import org.fentanylsolutions.uraltezauber.common.protection.SpellProtections;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Transient, server-authorized time fields. Never writes persistent updateBlocked/NoAI flags. */
public final class TimeDilation {

    public static final TimeDilation INSTANCE = new TimeDilation();
    public static final int MAX_TARGETS = 512;
    private static final Map<World, State> WORLDS = Collections.synchronizedMap(new WeakHashMap<>());

    private static State state(World world) {
        return WORLDS.computeIfAbsent(world, w -> new State());
    }

    public static boolean host(Entity entity) {
        return entity instanceof EntityLivingBase living && ModPotions.slowTime != null
            && living.isEntityAlive()
            && living.isPotionActive(ModPotions.slowTime);
    }

    /** The interval of a field in which time stands still: nothing inside updates at all. */
    public static final int FROZEN = 255;

    public static int intervalFor(int amplifier) {
        return 6 + 4 * Math.max(0, Math.min(62, amplifier));
    }

    public static void begin(World world) {
        if (UralteZauber.isDebugMode()) {
            State state = state(world);
            state.debugField = false;
            for (Object object : world.loadedEntityList)
                if (object instanceof EntityTimeBubble bubble && !bubble.isDead && !bubble.accelerated()) {
                    state.debugField = true;
                    break;
                }
        }
        if (world.isRemote) {
            State state = state(world);
            state.clientTick++;
            if (world.getTotalWorldTime() - state.receivedAt > 40) state.intervals.clear();
            return;
        }
        boolean any = false;
        for (Object object : world.loadedEntityList) if (object instanceof Entity entity && host(entity)) {
            any = true;
            break;
        }
        double radius = any ? SpellDataManager.current()
            .require(SpellIds.SLOW_TIME)
            .getBaseProperties()
            .require(BuiltInSpellProperties.EFFECT_RADIUS) : 0;
        rebuild(world, radius);
    }

    public static void rebuild(World world, double radius) {
        State state = state(world);
        state.legacyRadius = radius;
        Map<Integer, Integer> next = new HashMap<>();
        var entities = new ArrayList<>(world.loadedEntityList);
        for (Object object : entities) {
            if (!(object instanceof EntityTimeBubble bubble) || bubble.isDead
                || bubble.accelerated()
                || bubble.remaining(0) <= 0) continue;
            for (Object value : world.getEntitiesWithinAABBExcludingEntity(bubble, bubble.boundingBox)) {
                Entity target = (Entity) value;
                if (bubble.getSpellOwnerId()
                    .equals(target.getUniqueID())
                    || !eligible(bubble, target, bubble.getRadius(), bubble.getOwnerIdentity())) continue;
                if (next.size() < MAX_TARGETS || next.containsKey(target.getEntityId()))
                    next.merge(target.getEntityId(), bubble.interval(), Math::max);
            }
        }
        if (Double.isFinite(radius) && radius > 0 && radius <= 32) {
            // One stable snapshot: entity updates/spawns never mutate an iterator retained by this effect.
            for (Object object : entities) if (object instanceof EntityLivingBase source && host(source)) {
                PotionEffect effect = source.getActivePotionEffect(ModPotions.slowTime);
                int interval = intervalFor(effect.getAmplifier());
                OwnerIdentity owner = OwnerIdentity.of(source);
                for (Object value : entities)
                    if (value instanceof Entity target && eligible(source, target, radius, owner)) {
                        if (next.size() >= MAX_TARGETS && !next.containsKey(target.getEntityId())) continue;
                        next.merge(target.getEntityId(), interval, Math::max);
                    }
            }
        }
        boolean changed = !next.equals(state.intervals);
        // Resume native client flight with the current velocity, not the launch velocity.
        for (Object object : entities) if (object instanceof Entity target && trackedMotion(target)
            && state.intervals.getOrDefault(target.getEntityId(), 1) > 1
            && !next.containsKey(target.getEntityId())) {
                target.isAirBorne = true;
                target.velocityChanged = true;
            }
        state.intervals = next;
        if (world instanceof WorldServer && (changed || !next.isEmpty() && world.getTotalWorldTime() % 20 == 0))
            UralteZauberNetwork.sendTimeDilation(world, next);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void join(EntityJoinWorldEvent event) {
        enrollSpawn(event.entity);
    }

    /** Join runs before the first physics tick AND before vanilla sends the spawn packet. */
    public static void enrollSpawn(Entity target) {
        World world = target.worldObj;
        if (world.isRemote || target instanceof EntityMagicConstruct) return;
        State state = state(world);
        int interval = 1;
        for (Object object : world.loadedEntityList) {
            if (object instanceof EntityTimeBubble bubble && !bubble.isDead
                && !bubble.accelerated()
                && bubble.remaining(0) > 0
                && !bubble.getSpellOwnerId()
                    .equals(target.getUniqueID())
                && eligible(bubble, target, bubble.getRadius(), bubble.getOwnerIdentity())) {
                interval = Math.max(interval, bubble.interval());
            } else if (object instanceof EntityLivingBase source && host(source)
                && state.legacyRadius > 0
                && state.legacyRadius <= 32
                && eligible(source, target, state.legacyRadius, OwnerIdentity.of(source))) {
                    interval = Math.max(
                        interval,
                        intervalFor(
                            source.getActivePotionEffect(ModPotions.slowTime)
                                .getAmplifier()));
                }
        }
        if (interval <= 1
            || state.intervals.size() >= MAX_TARGETS && !state.intervals.containsKey(target.getEntityId())) return;
        state.intervals.put(target.getEntityId(), interval);
        // Cache membership by ID even before that entity exists client-side. Waiting for
        // next world's rebuild lets short-range projectiles arrive before they ever slow.
        if (world instanceof WorldServer) UralteZauberNetwork.sendTimeDilation(world, state.intervals);
    }

    private static boolean eligible(Entity host, Entity target, double radius, OwnerIdentity owner) {
        if (target == host || target.isDead
            || target instanceof EntityMagicConstruct
            || Possession.controller(target) != null
            || host(target)
            || target.worldObj != host.worldObj
            || target.ridingEntity != null
            || target.riddenByEntity != null
            || target.getDistanceSq(host.posX, host.posY, host.posZ) > radius * radius) return false;
        if (target instanceof EntityPlayer && !GameplayConfig.slowTimeAffectsPlayers) return false;
        return target instanceof EntityLivingBase living ? SpellMovement.canMove(owner, living)
            : SpellProtections.canMove(owner, target);
    }

    public static void receive(World world, long serverTime, Map<Integer, Integer> intervals) {
        State state = state(world);
        state.intervals = new HashMap<>(intervals);
        state.receivedAt = world.getTotalWorldTime();
        state.clockOffset = serverTime - world.getTotalWorldTime();
    }

    public static int interval(Entity entity) {
        if (entity == null || entity.worldObj == null
            || entity.isDead
            || host(entity)
            || entity.ridingEntity != null
            || entity.riddenByEntity != null) return 1;
        State state = WORLDS.get(entity.worldObj);
        return state == null ? 1 : state.intervals.getOrDefault(entity.getEntityId(), 1);
    }

    public static int phase(Entity entity, int interval) {
        State state = state(entity.worldObj);
        return (int) Math
            .floorMod(entity.worldObj.getTotalWorldTime() + state.clockOffset + entity.getEntityId(), (long) interval);
    }

    public static boolean skip(Entity entity) {
        int interval = interval(entity);
        traceMotion(entity, interval, "tick");
        if (interval == FROZEN) {
            hold(entity);
            return true;
        }
        if (!entity.worldObj.isRemote) return interval > 1 && phase(entity, interval) != 0;
        State state = state(entity.worldObj);
        if (interval <= 1) {
            state.visualClocks.remove(entity);
            return false;
        }
        // Non-living entities often simulate locally and snap to sparse tracking packets.
        // Render authoritative motion instead of racing a second trajectory. Keep visual
        // age advancing even for stationary items; it must not depend on packet frequency.
        if (trackedMotion(entity)) {
            if (!state.visualClocks.containsKey(entity)) {
                VisualClock clock = new VisualClock();
                clock.lastStep = state.clientTick;
                clock.interval = interval;
                state.visualClocks.put(entity, clock);
                // No prior authoritative step to interpolate yet. In particular, don't
                // replay a pre-membership vanilla movement every partial-tick cycle.
                entity.prevPosX = entity.lastTickPosX = entity.posX;
                entity.prevPosY = entity.lastTickPosY = entity.posY;
                entity.prevPosZ = entity.lastTickPosZ = entity.posZ;
                entity.prevRotationYaw = entity.rotationYaw;
                entity.prevRotationPitch = entity.rotationPitch;
            }
            if (entity.ticksExisted == 0 || (state.clientTick + entity.getEntityId()) % interval == 0)
                entity.ticksExisted++;
            return true;
        }
        VisualClock clock = state.visualClocks.computeIfAbsent(entity, key -> new VisualClock());
        if (state.clientTick < clock.nextStep) return true;
        clock.lastStep = state.clientTick;
        clock.nextStep = state.clientTick + interval;
        clock.interval = interval;
        return false;
    }

    /**
     * Keeps an entity in stopped time exactly where it is, so it renders still rather than between two old frames. Its
     * invulnerability after a hit still runs out, or one hit would make it untouchable until time resumes.
     */
    private static void hold(Entity entity) {
        entity.prevPosX = entity.lastTickPosX = entity.posX;
        entity.prevPosY = entity.lastTickPosY = entity.posY;
        entity.prevPosZ = entity.lastTickPosZ = entity.posZ;
        entity.prevRotationYaw = entity.rotationYaw;
        entity.prevRotationPitch = entity.rotationPitch;
        if (entity instanceof EntityLivingBase living) {
            living.prevRenderYawOffset = living.renderYawOffset;
            living.prevRotationYawHead = living.rotationYawHead;
            // A hit swings the legs to full stride; frozen, they keep the stride they had
            living.limbSwingAmount = living.prevLimbSwingAmount;
            living.prevSwingProgress = living.swingProgress;
            if (!entity.worldObj.isRemote && living.hurtResistantTime > 0) living.hurtResistantTime--;
        }
    }

    public static void afterStep(Entity entity) {
        if (!entity.worldObj.isRemote && trackedMotion(entity) && interval(entity) > 1) {
            // E.g. vanilla tracks arrows only every 20 real ticks. Send each actual slowed
            // step through the normal tracker, including velocity for when the field ends.
            entity.isAirBorne = true;
            entity.velocityChanged = true;
        }
    }

    private static boolean trackedMotion(Entity entity) {
        // Living entities already have native network interpolation (scaled by our living hook).
        // This shared path also covers modded projectiles/items/empty vehicles, without class lists.
        return !(entity instanceof EntityLivingBase);
    }

    public static boolean receiveTrackedPosition(Entity entity, double x, double y, double z, float yaw, float pitch) {
        int interval = interval(entity);
        traceMotion(entity, interval, "packet");
        if (!entity.worldObj.isRemote || !trackedMotion(entity) || interval <= 1) return false;
        // Look-only/periodic packets can repeat a position mid-step; don't restart its interpolation.
        if (entity.getDistanceSq(x, y, z) < 1.0E-12
            && Math.abs(MathHelper.wrapAngleTo180_float(yaw - entity.rotationYaw)) < 1.0E-4
            && Math.abs(MathHelper.wrapAngleTo180_float(pitch - entity.rotationPitch)) < 1.0E-4) return true;
        State state = state(entity.worldObj);
        VisualClock clock = state.visualClocks.get(entity);
        float partial = clock == null ? 1 : renderPartial(entity, 0);
        double fromX = entity.lastTickPosX + (entity.posX - entity.lastTickPosX) * partial;
        double fromY = entity.lastTickPosY + (entity.posY - entity.lastTickPosY) * partial;
        double fromZ = entity.lastTickPosZ + (entity.posZ - entity.lastTickPosZ) * partial;
        float fromYaw = entity.prevRotationYaw
            + MathHelper.wrapAngleTo180_float(entity.rotationYaw - entity.prevRotationYaw) * partial;
        float fromPitch = entity.prevRotationPitch
            + MathHelper.wrapAngleTo180_float(entity.rotationPitch - entity.prevRotationPitch) * partial;
        entity.setPosition(x, y, z);
        entity.prevPosX = entity.lastTickPosX = fromX;
        entity.prevPosY = entity.lastTickPosY = fromY;
        entity.prevPosZ = entity.lastTickPosZ = fromZ;
        entity.prevRotationYaw = fromYaw;
        entity.prevRotationPitch = fromPitch;
        entity.rotationYaw = fromYaw + MathHelper.wrapAngleTo180_float(yaw - fromYaw);
        entity.rotationPitch = fromPitch + MathHelper.wrapAngleTo180_float(pitch - fromPitch);
        clock = state.visualClocks.computeIfAbsent(entity, key -> new VisualClock());
        clock.lastStep = state.clientTick;
        clock.nextStep = state.clientTick + interval;
        clock.interval = interval;
        return true;
    }

    private static void traceMotion(Entity entity, int interval, String event) {
        if (!UralteZauber.isDebugMode() || !trackedMotion(entity) || entity instanceof EntityMagicConstruct) return;
        State state = state(entity.worldObj);
        if (!state.debugField) return;
        int id = entity.getEntityId();
        Integer samples = state.debugSamples.get(id);
        if (samples == null) {
            if (state.debugSamples.size() >= 4
                || entity.motionX * entity.motionX + entity.motionY * entity.motionY + entity.motionZ * entity.motionZ
                    < .04)
                return;
            boolean nearField = false;
            for (Object object : entity.worldObj.loadedEntityList) if (object instanceof EntityTimeBubble bubble
                && !bubble.isDead
                && !bubble.accelerated()
                && entity.getDistanceSq(bubble.posX, bubble.posY, bubble.posZ) < Math.pow(bubble.getRadius() + 4, 2)) {
                    nearField = true;
                    break;
                }
            if (!nearField) return;
            samples = 0;
        }
        if (samples >= 36) return;
        state.debugSamples.put(id, samples + 1);
        UralteZauber.LOG.info(
            "[time-motion] side={} event={} time={} id={} type={} interval={} age={} pos=({},{},{}) last=({},{},{}) velocity=({},{},{})",
            entity.worldObj.isRemote ? "client" : "server",
            event,
            entity.worldObj.getTotalWorldTime(),
            id,
            entity.getClass()
                .getSimpleName(),
            interval,
            entity.ticksExisted,
            entity.posX,
            entity.posY,
            entity.posZ,
            entity.lastTickPosX,
            entity.lastTickPosY,
            entity.lastTickPosZ,
            entity.motionX,
            entity.motionY,
            entity.motionZ);
    }

    public static float renderPartial(Entity entity, float partial) {
        int interval = interval(entity);
        if (interval <= 1 || !entity.worldObj.isRemote) return partial;
        // Stopped time renders one fixed moment; animations that blend between ticks, such as legs swinging after a
        // hit, would otherwise sweep back and forth every tick
        if (interval == FROZEN) return 1;
        State state = state(entity.worldObj);
        VisualClock clock = state.visualClocks.get(entity);
        return clock == null ? partial
            : Math.max(0, Math.min(1, (state.clientTick - clock.lastStep + partial) / clock.interval));
    }

    /** Packet cadence, not phase equality: client/server clocks cannot starve every movement packet. */
    public static boolean acceptPlayerPacket(EntityPlayer player) {
        int interval = interval(player);
        if (interval == FROZEN) return false;
        State state = state(player.worldObj);
        if (interval <= 1) {
            state.lastPlayerPacket.remove(player);
            return true;
        }
        long now = player.worldObj.getTotalWorldTime();
        Long previous = state.lastPlayerPacket.get(player);
        if (previous != null && now >= previous && now - previous < interval) return false;
        state.lastPlayerPacket.put(player, now);
        return true;
    }

    @SubscribeEvent
    public void unload(WorldEvent.Unload event) {
        WORLDS.remove(event.world);
    }

    private static final class State {

        Map<Integer, Integer> intervals = new HashMap<>();
        final Map<EntityPlayer, Long> lastPlayerPacket = new WeakHashMap<>();
        final Map<Entity, VisualClock> visualClocks = new WeakHashMap<>();
        final Map<Integer, Integer> debugSamples = new HashMap<>();
        boolean debugField;
        double legacyRadius;
        long clientTick;
        long receivedAt, clockOffset;
    }

    private static final class VisualClock {

        long lastStep, nextStep;
        int interval = 1;
    }

    private TimeDilation() {}
}
