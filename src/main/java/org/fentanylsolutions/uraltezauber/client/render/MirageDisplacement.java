package org.fentanylsolutions.uraltezauber.client.render;

import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.world.WorldEvent;

import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.world.CollisionSurface;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Tick-owned illusion placement and feedback; never changes live positions, yaw or collision. */
public final class MirageDisplacement {

    public static final MirageDisplacement INSTANCE = new MirageDisplacement();
    private static final Map<EntityLivingBase, State> CACHE = new WeakHashMap<>();
    private static final int BLINK_TICKS = 60;

    private static final class State {

        int started, updated = Integer.MIN_VALUE, blink;
        Offset offset;
        double previousY;
        double checkedX, checkedFeet, checkedZ;
    }

    @com.github.bsideup.jabel.Desugar
    public record Offset(int epoch, double x, double y, double z) {}

    public static Offset of(EntityLivingBase entity) {
        return of(entity, 1);
    }

    public static Offset of(EntityLivingBase entity, float partial) {
        if (!active(entity)) return null;
        State state = CACHE.get(entity);
        // Before the first client tick, show the undisplaced illusion. No render-owned effects or terrain scans.
        if (state == null) return new Offset(0, 0, 0, 0);
        Offset o = state.offset;
        return new Offset(o.epoch(), o.x(), state.previousY + (o.y() - state.previousY) * partial, o.z());
    }

    private static boolean active(EntityLivingBase entity) {
        return ModPotions.mirage != null && entity.isPotionActive(ModPotions.mirage);
    }

    @SubscribeEvent
    public void tick(LivingEvent.LivingUpdateEvent event) {
        EntityLivingBase entity = event.entityLiving;
        if (!entity.worldObj.isRemote) return;
        if (!active(entity) || entity.isDead) {
            CACHE.remove(entity);
            return;
        }
        State state = CACHE.get(entity);
        boolean fresh = state == null;
        if (fresh) {
            state = new State();
            state.started = entity.ticksExisted;
            state.offset = new Offset(0, 0, 0, 0);
            CACHE.put(entity, state);
        }
        if (state.updated == entity.ticksExisted) return;
        state.updated = entity.ticksExisted;
        int blink = epoch(entity.ticksExisted - state.started);
        Offset old = state.offset;
        boolean changed = fresh || blink != state.blink;
        state.previousY = old.y();
        // Stationary illusions reuse their support result; periodically recheck for broken/replaced blocks.
        if (!changed && state.checkedX == entity.posX
            && state.checkedFeet == entity.boundingBox.minY
            && state.checkedZ == entity.posZ
            && entity.ticksExisted % 5 != 0) return;
        state.checkedX = entity.posX;
        state.checkedFeet = entity.boundingBox.minY;
        state.checkedZ = entity.posZ;
        Offset next = changed ? choose(entity, blink, old) : grounded(entity, old);
        if (next == null) {
            // Losing support is a safety correction, not an opportunity to blink every moving tick.
            // Wait for the next scheduled blink before searching for another displaced position.
            next = new Offset(blink, 0, 0, 0);
            changed = true;
        }
        state.blink = blink;
        state.previousY = changed ? next.y() : old.y();
        state.offset = next;
        if (changed && (fresh || Math.abs(next.x() - old.x()) + Math.abs(next.z() - old.z()) > .25))
            blink(entity, old, next);
    }

    private static Offset choose(EntityLivingBase entity, int blink, Offset old) {
        for (int attempt = 0; attempt < 8; attempt++) {
            Offset candidate = sample(entity.getEntityId() + attempt * 193, blink * BLINK_TICKS);
            if (Math.hypot(candidate.x() - old.x(), candidate.z() - old.z()) < .75) continue;
            Offset grounded = grounded(entity, candidate);
            if (grounded != null) return grounded;
        }
        return new Offset(blink, 0, 0, 0); // Prefer the real position over a floating/clipped illusion.
    }

    private static Offset grounded(EntityLivingBase entity, Offset candidate) {
        double feet = entity.boundingBox.minY;
        Double source = ground(entity, entity.posX, feet, entity.posZ);
        Double destination = ground(entity, entity.posX + candidate.x(), feet, entity.posZ + candidate.z());
        if (source == null || destination == null) return null;
        double y = destination - source; // Preserve the real jump/fall height above its supporting surface.
        AxisAlignedBB bounds = entity.boundingBox.getOffsetBoundingBox(candidate.x(), y, candidate.z())
            .contract(.02, .001, .02);
        if (!entity.worldObj.getCollidingBoundingBoxes(entity, bounds)
            .isEmpty()) return null;
        return new Offset(candidate.epoch(), candidate.x(), y, candidate.z());
    }

    private static Double ground(EntityLivingBase entity, double x, double feet, double z) {
        int bx = MathHelper.floor_double(x), bz = MathHelper.floor_double(z);
        for (int by = MathHelper.floor_double(feet + .75); by >= MathHelper.floor_double(feet - 3); by--) {
            if (!entity.worldObj.blockExists(bx, by, bz)) continue;
            Double top = CollisionSurface.topOfBlock(entity.worldObj, bx, by, bz);
            if (top == null || top > feet + 1 || top < feet - 2.5) continue;
            double half = Math.max(.05, entity.width * .5 - .03);
            boolean supported = true;
            for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) {
                double px = x + sx * half, pz = z + sz * half;
                if (!entity.worldObj.blockExists(MathHelper.floor_double(px), by, MathHelper.floor_double(pz))
                    || !CollisionSurface.supportsPoint(entity.worldObj, px, top, pz)) supported = false;
            }
            if (supported) return top;
        }
        return null;
    }

    private static void blink(EntityLivingBase entity, Offset old, Offset next) {
        var player = Minecraft.getMinecraft().thePlayer;
        if (player == null || entity.getDistanceSqToEntity(player) > 32 * 32) return;
        for (Offset point : new Offset[] { old, next }) {
            double x = entity.posX + point.x(), y = entity.boundingBox.minY + point.y(), z = entity.posZ + point.z();
            for (int i = 0; i < 18; i++) entity.worldObj.spawnParticle(
                "portal",
                x + (entity.getRNG()
                    .nextDouble() - .5) * entity.width * 1.5,
                y + entity.getRNG()
                    .nextDouble() * entity.height,
                z + (entity.getRNG()
                    .nextDouble() - .5) * entity.width * 1.5,
                (entity.getRNG()
                    .nextDouble() - .5) * .5,
                .05,
                (entity.getRNG()
                    .nextDouble() - .5) * .5);
        }
        entity.worldObj.playSound(
            entity.posX + next.x(),
            entity.boundingBox.minY + next.y(),
            entity.posZ + next.z(),
            "mob.endermen.portal",
            .35F,
            1.25F,
            false);
    }

    @SubscribeEvent
    public void unload(WorldEvent.Unload event) {
        if (event.world.isRemote) CACHE.clear();
    }

    static int epoch(int ticks) {
        return Math.max(0, ticks) / BLINK_TICKS;
    }

    static Offset sample(int entityId, int ticks) {
        int epoch = epoch(ticks);
        var random = new Random(epoch + entityId * 73471L);
        double angle = random.nextDouble() * Math.PI * 2, distance = 1 + random.nextDouble() * 2;
        return new Offset(epoch, Math.cos(angle) * distance, 0, Math.sin(angle) * distance);
    }

    private MirageDisplacement() {}
}
