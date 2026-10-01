package org.fentanylsolutions.uraltezauber.common.spell;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.event.world.WorldEvent;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.api.spell.casting.ContinuousSpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.protection.SpellBlockDamage;
import org.fentanylsolutions.uraltezauber.common.protection.SpellProtections;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Queues already-authorized extra ticks until vanilla has finished iterating entities/tiles. */
public final class TimeAcceleration {

    public static final TimeAcceleration INSTANCE = new TimeAcceleration();
    private static final Map<World, Map<UUID, ContinuousSpellCastContext>> PENDING = java.util.Collections
        .synchronizedMap(new WeakHashMap<>());
    private static final Map<World, Map<UUID, Cache>> CACHES = java.util.Collections
        .synchronizedMap(new WeakHashMap<>());
    private static boolean processing;

    public static int extraTicks(double potency, double base) {
        double value = (2 * potency - 1) * base;
        return Double.isFinite(value) ? Math.max(0, Math.min(8, (int) Math.ceil(value))) : 0;
    }

    public static boolean queue(ContinuousSpellCastContext context) {
        if (processing || context.getWorld().isRemote || !(context.getCaster() instanceof EntityPlayer)) return false;
        var p = context.getProfile();
        var properties = p.getDefinition()
            .getBaseProperties();
        double radius = p.scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        double potency = p.getModifiers()
            .get(BuiltInSpellModifiers.POTENCY);
        if (radius <= 0 || radius > 16 || !Double.isFinite(radius)) return false;
        int extra = extraTicks(potency, properties.require(BuiltInSpellProperties.EXTRA_TICKS));
        if (extra == 0 && !GameplayConfig.worldTimeManipulation) return false;
        PENDING.computeIfAbsent(context.getWorld(), w -> new HashMap<>())
            .put(
                context.getOwner()
                    .getId(),
                context);
        return true;
    }

    @SubscribeEvent
    public void tick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote) return;
        var pending = PENDING.remove(event.world);
        if (processing) return;
        if (pending == null) pending = java.util.Collections.emptyMap();
        processing = true;
        try {
            // A world-wide budget prevents many simultaneous casters multiplying the tick cost without bound.
            int budget = Math.max(64, Math.min(32768, GameplayConfig.timeAccelerationTickBudget));
            for (Object object : new ArrayList<>(event.world.loadedEntityList)) {
                if (budget <= 0) break;
                if (object instanceof org.fentanylsolutions.uraltezauber.common.entity.EntityTimeBubble bubble
                    && !bubble.isDead
                    && bubble.accelerated()
                    && bubble.remaining(0) > 0) {
                    budget -= advance(
                        bubble.getOwnerIdentity(),
                        event.world,
                        bubble.posX,
                        bubble.posY,
                        bubble.posZ,
                        bubble.getRadius(),
                        bubble.extraTicks(),
                        budget);
                }
            }
            boolean clockChanged = false;
            for (var context : pending.values()) {
                if (!context.requireCaster()
                    .isEntityAlive() || context.requireCaster().worldObj != event.world) continue;
                var p = context.getProfile();
                var properties = p.getDefinition()
                    .getBaseProperties();
                double potency = p.getModifiers()
                    .get(BuiltInSpellModifiers.POTENCY);
                if (GameplayConfig.worldTimeManipulation) {
                    long addition = (long) Math
                        .min(24000, properties.require(BuiltInSpellProperties.TIME_INCREMENT) * potency);
                    long current = event.world.getWorldTime();
                    event.world.setWorldTime(current > Long.MAX_VALUE - addition ? Long.MAX_VALUE : current + addition);
                    clockChanged |= addition > 0;
                }
                if (budget <= 0) continue;
                int extra = extraTicks(potency, properties.require(BuiltInSpellProperties.EXTRA_TICKS));
                budget -= advance(
                    context.getOwner(),
                    event.world,
                    context.requireCaster().posX,
                    context.requireCaster().boundingBox.minY,
                    context.requireCaster().posZ,
                    p.scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS),
                    extra,
                    budget);
            }
            // Vanilla normally synchronizes time once per second. During acceleration that would make the sky jump.
            if (clockChanged) {
                var packet = new net.minecraft.network.play.server.S03PacketTimeUpdate(
                    event.world.getTotalWorldTime(),
                    event.world.getWorldTime(),
                    event.world.getGameRules()
                        .getGameRuleBooleanValue("doDaylightCycle"));
                for (Object object : event.world.playerEntities)
                    if (object instanceof net.minecraft.entity.player.EntityPlayerMP player)
                        player.playerNetServerHandler.sendPacket(packet);
            }
        } finally {
            processing = false;
        }
    }

    static int advance(OwnerIdentity owner, World world, double x, double y, double z, double radius, int extra,
        int budget) {
        if (world.isRemote || extra <= 0 || budget <= 0 || radius <= 0 || radius > 16 || !Double.isFinite(radius))
            return 0;
        int used = 0;
        var entities = new ArrayList<>(
            world.getEntitiesWithinAABB(
                Entity.class,
                AxisAlignedBB.getBoundingBox(x - radius, y - radius, z - radius, x + radius, y + radius, z + radius)));
        for (int i = 0; i < extra; i++) for (Object object : entities) {
            if (used >= budget) return used;
            Entity target = (Entity) object;
            if (target instanceof EntityPlayer || target.isDead
                || target instanceof org.fentanylsolutions.uraltezauber.common.entity.EntityMagicConstruct
                || Possession.controller(target) != null
                || TimeDilation.interval(target) > 1
                || target.worldObj != world
                || target.ridingEntity != null
                || target.riddenByEntity != null
                || target.getDistanceSq(x, y, z) > radius * radius
                || !SpellProtections.canMove(owner, target)) continue;
            world.updateEntity(target);
            used++;
        }
        if (!SpellBlockDamage.isAllowed(owner, world)) return used;
        Cache cache = CACHES.computeIfAbsent(world, w -> new HashMap<>())
            .computeIfAbsent(owner.getId(), id -> new Cache());
        cache.scan(world, MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z), radius);
        // Revalidate every callback target: one accelerated tick can consume/replace its block or tile.
        for (int i = 0; i < extra; i++) for (Cell cell : cache.cells) {
            if (used >= budget) return used;
            if (!world.blockExists(cell.x, cell.y, cell.z)
                || !SpellProtections.canEditBlock(owner, world, cell.x, cell.y, cell.z)) continue;
            Block block = world.getBlock(cell.x, cell.y, cell.z);
            if (block != cell.block) continue;
            var tile = world.getTileEntity(cell.x, cell.y, cell.z);
            if (tile != null && !tile.isInvalid() && tile.canUpdate()) {
                tile.updateEntity();
                used++;
            }
            if (used >= budget) return used;
            if (block.getTickRandomly() && world.getBlock(cell.x, cell.y, cell.z) == block) {
                block.updateTick(world, cell.x, cell.y, cell.z, world.rand);
                used++;
            }
        }
        return used;
    }

    @SubscribeEvent
    public void unload(WorldEvent.Unload event) {
        PENDING.remove(event.world);
        CACHES.remove(event.world);
    }

    @SubscribeEvent
    public void logout(cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent event) {
        var pending = PENDING.get(event.player.worldObj);
        if (pending != null) pending.remove(event.player.getUniqueID());
        var caches = CACHES.get(event.player.worldObj);
        if (caches != null) caches.remove(event.player.getUniqueID());
    }

    private static final class Cache {

        int x, y, z, reach, cursor;
        double radius = -1;
        long scannedAt;
        final List<Cell> cells = new ArrayList<>();

        void scan(World world, int x, int y, int z, double radius) {
            int size = (int) Math.ceil(radius) * 2 + 1;
            if (this.radius != radius || this.x != x
                || this.y != y
                || this.z != z
                || cursor >= size * size * size && world.getTotalWorldTime() - scannedAt >= 10) {
                this.x = x;
                this.y = y;
                this.z = z;
                this.radius = radius;
                reach = (int) Math.ceil(radius);
                cursor = 0;
                cells.clear();
                scannedAt = world.getTotalWorldTime();
            }
            // Ground-height layers first; at most 4096 candidate checks per cast tick, only on refresh.
            int limit = Math.min(size * size * size, cursor + 4096);
            for (; cursor < limit; cursor++) {
                int layer = cursor / (size * size), dy = layer % 2 == 0 ? layer / 2 : -(layer + 1) / 2;
                int dx = cursor % size - reach, dz = cursor / size % size - reach;
                if (dx * dx + dy * dy + dz * dz > radius * radius || !world.blockExists(x + dx, y + dy, z + dz))
                    continue;
                Block block = world.getBlock(x + dx, y + dy, z + dz);
                var tile = world.getTileEntity(x + dx, y + dy, z + dz);
                if (block.getTickRandomly() || tile != null && tile.canUpdate())
                    cells.add(new Cell(x + dx, y + dy, z + dz, block));
            }
        }
    }

    @com.github.bsideup.jabel.Desugar
    private record Cell(int x, int y, int z, Block block) {}

    private TimeAcceleration() {}
}
