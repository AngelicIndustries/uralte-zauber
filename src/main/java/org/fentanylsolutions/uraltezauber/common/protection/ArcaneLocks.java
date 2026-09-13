package org.fentanylsolutions.uraltezauber.common.protection;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.event.world.ChunkWatchEvent;
import net.minecraftforge.event.world.ExplosionEvent;
import net.minecraftforge.event.world.WorldEvent;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.ownership.SpellRelations;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Persistent tile-data lock. Adjacent chest halves are always considered, even if placed after locking. */
public final class ArcaneLocks {

    public static final ArcaneLocks INSTANCE = new ArcaneLocks();
    private static final String KEY = "uraltezauberArcaneLockOwner";
    private static final java.util.Map<TileEntity, UUID> OWNERS = java.util.Collections
        .synchronizedMap(new java.util.WeakHashMap<>());
    private static final java.util.Map<TileEntity, Long> DENIAL_PULSES = java.util.Collections
        .synchronizedMap(new java.util.WeakHashMap<>());
    /* Client visual state. The second index makes chunk unload removal proportional to one chunk. */
    private static final Object CLIENT_LOCK = new Object();
    private static final java.util.Set<ClientLockKey> CLIENT_LOCKS = new java.util.HashSet<>();
    private static final java.util.Map<ClientChunkKey, java.util.Set<ClientLockKey>> CLIENT_BY_CHUNK = new java.util.HashMap<>();

    private static final class ClientLockKey {

        final int dimension, x, y, z;

        ClientLockKey(int dimension, int x, int y, int z) {
            this.dimension = dimension;
            this.x = x;
            this.y = y;
            this.z = z;
        }

        @Override
        public int hashCode() {
            return (((dimension * 31 + x) * 31 + y) * 31 + z);
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof ClientLockKey k)) return false;
            return dimension == k.dimension && x == k.x && y == k.y && z == k.z;
        }
    }

    private static final class ClientChunkKey {

        final int dimension, x, z;

        ClientChunkKey(int dimension, int x, int z) {
            this.dimension = dimension;
            this.x = x;
            this.z = z;
        }

        @Override
        public int hashCode() {
            return (dimension * 31 + x) * 31 + z;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof ClientChunkKey k)) return false;
            return dimension == k.dimension && x == k.x && z == k.z;
        }
    }

    /** Query used by client renderers; server calls retain the authoritative tile/NBT path. */
    public static boolean isClientLocked(int dimension, int x, int y, int z) {
        synchronized (CLIENT_LOCK) {
            return CLIENT_LOCKS.contains(new ClientLockKey(dimension, x, y, z));
        }
    }

    public static void receiveClientState(int dimension, int x, int y, int z, boolean locked) {
        ClientLockKey key = new ClientLockKey(dimension, x, y, z);
        ClientChunkKey chunk = new ClientChunkKey(dimension, x >> 4, z >> 4);
        synchronized (CLIENT_LOCK) {
            if (locked) {
                if (CLIENT_LOCKS.add(key)) CLIENT_BY_CHUNK.computeIfAbsent(chunk, ignored -> new java.util.HashSet<>())
                    .add(key);
            } else {
                CLIENT_LOCKS.remove(key);
                java.util.Set<ClientLockKey> entries = CLIENT_BY_CHUNK.get(chunk);
                if (entries != null) {
                    entries.remove(key);
                    if (entries.isEmpty()) CLIENT_BY_CHUNK.remove(chunk);
                }
            }
        }
    }

    private static void clearClientChunk(int dimension, int chunkX, int chunkZ) {
        synchronized (CLIENT_LOCK) {
            java.util.Set<ClientLockKey> entries = CLIENT_BY_CHUNK
                .remove(new ClientChunkKey(dimension, chunkX, chunkZ));
            if (entries != null) CLIENT_LOCKS.removeAll(entries);
        }
    }

    private static void clearClientWorld(int dimension) {
        synchronized (CLIENT_LOCK) {
            CLIENT_BY_CHUNK.entrySet()
                .removeIf(entry -> {
                    if (entry.getKey().dimension == dimension) {
                        CLIENT_LOCKS.removeAll(entry.getValue());
                        return true;
                    }
                    return false;
                });
        }
    }

    public static UUID owner(TileEntity tile) {
        return tile == null ? null : OWNERS.get(tile);
    }

    public static void read(TileEntity tile, net.minecraft.nbt.NBTTagCompound tag) {
        if (!tag.hasKey(KEY, 8)) {
            setOwner(tile, null);
            return;
        }
        try {
            setOwner(tile, UUID.fromString(tag.getString(KEY)));
        } catch (IllegalArgumentException invalid) {
            setOwner(tile, new UUID(0, 0));
        } // Corrupt locks fail closed.
    }

    public static void write(TileEntity tile, net.minecraft.nbt.NBTTagCompound tag) {
        UUID id = owner(tile);
        if (id == null) tag.removeTag(KEY);
        else tag.setString(KEY, id.toString());
    }

    public static boolean isLocked(net.minecraft.world.IBlockAccess world, int x, int y, int z) {
        if (world instanceof World level && level.isRemote) return isClientLocked(level.provider.dimensionId, x, y, z);
        return world instanceof World level ? connected(level, x, y, z).stream()
            .anyMatch(tile -> owner(tile) != null) : owner(world.getTileEntity(x, y, z)) != null;
    }

    /** Constant-time client query for renderers that already have the tile entity. */
    public static boolean isClientLocked(TileEntity tile) {
        return tile != null && tile.getWorldObj() != null
            && isClientLocked(tile.getWorldObj().provider.dimensionId, tile.xCoord, tile.yCoord, tile.zCoord);
    }

    public static boolean bypass(EntityPlayer player) {
        return player.capabilities.isCreativeMode
            && (GameplayConfig.creativeBypassesArcaneLock || player.canCommandSenderUseCommand(2, "gamemode"));
    }

    public static List<TileEntity> connected(World world, int x, int y, int z) {
        List<TileEntity> result = new ArrayList<>(2);
        if (!world.blockExists(x, y, z)) return result;
        TileEntity first = world.getTileEntity(x, y, z);
        if (first == null) return result;
        result.add(first);
        if (first instanceof TileEntityChest) {
            int[] dx = { -1, 1, 0, 0 }, dz = { 0, 0, -1, 1 };
            for (int i = 0; i < 4; i++) if (world.blockExists(x + dx[i], y, z + dz[i])
                && world.getBlock(x + dx[i], y, z + dz[i]) == world.getBlock(x, y, z)
                && world.getTileEntity(x + dx[i], y, z + dz[i]) instanceof TileEntityChest other) result.add(other);
        }
        return result;
    }

    public static boolean canAccess(EntityPlayer player, World world, int x, int y, int z) {
        if (bypass(player)) return true;
        for (var tile : connected(world, x, y, z)) {
            UUID id = owner(tile);
            if (id != null && !id.equals(player.getUniqueID())) {
                var online = world.func_152378_a(id);
                if (online == null || !SpellRelations.isAllied(OwnerIdentity.of(online), OwnerIdentity.of(player)))
                    return false;
            }
        }
        return true;
    }

    public static boolean canBreak(OwnerIdentity actor, World world, int x, int y, int z) {
        if (actor.getEntity() instanceof EntityPlayer player && bypass(player)) return true;
        for (var tile : connected(world, x, y, z)) {
            UUID id = owner(tile);
            if (id != null && !id.equals(actor.getId())) return false;
        }
        return true;
    }

    public static boolean toggle(EntityPlayer player, int x, int y, int z) {
        World world = player.worldObj;
        if (world.isRemote) return false;
        List<TileEntity> tiles = connected(world, x, y, z);
        if (tiles.isEmpty()) return false;
        boolean unlock = owner(tiles.get(0)) != null;
        for (var tile : tiles) {
            UUID id = owner(tile);
            if (id != null && !id.equals(player.getUniqueID()) && !bypass(player)) return false;
            if (!world.canMineBlock(player, tile.xCoord, tile.yCoord, tile.zCoord)
                || !player.canPlayerEdit(tile.xCoord, tile.yCoord, tile.zCoord, 1, player.getHeldItem())
                || !SpellProtections
                    .canEditBlock(OwnerIdentity.of(player), world, tile.xCoord, tile.yCoord, tile.zCoord)
                || !BlockInteractions.canInteract(player, world, tile.xCoord, tile.yCoord, tile.zCoord)) return false;
        }
        // Permission providers may run arbitrary callbacks. Never mutate a replacement tile.
        for (var tile : tiles) if (world.getTileEntity(tile.xCoord, tile.yCoord, tile.zCoord) != tile) return false;
        for (var tile : tiles) {
            setOwner(tile, unlock ? null : player.getUniqueID());
            tile.markDirty();
            world.markBlockForUpdate(tile.xCoord, tile.yCoord, tile.zCoord);
            UralteZauberNetwork.broadcastArcaneLockTransition(world, tile.xCoord, tile.yCoord, tile.zCoord, !unlock);
        }
        return true;
    }

    static void setOwner(TileEntity tile, UUID id) {
        if (id == null) OWNERS.remove(tile);
        else OWNERS.put(tile, id);
    }

    @SubscribeEvent
    public void interact(PlayerInteractEvent event) {
        if (event.world.isRemote || event.action == PlayerInteractEvent.Action.RIGHT_CLICK_AIR) return;
        boolean permitted = event.action == PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK
            ? canAccess(event.entityPlayer, event.world, event.x, event.y, event.z)
            : canBreak(OwnerIdentity.of(event.entityPlayer), event.world, event.x, event.y, event.z);
        if (!permitted) event.setCanceled(true);
        if (!permitted && event.action == PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK) {
            List<TileEntity> tiles = connected(event.world, event.x, event.y, event.z);
            TileEntity primary = tiles.stream()
                .min(
                    java.util.Comparator.comparingInt((TileEntity tile) -> tile.xCoord)
                        .thenComparingInt(tile -> tile.zCoord))
                .orElse(null);
            if (primary != null) {
                long now = event.world.getTotalWorldTime();
                Long previous = DENIAL_PULSES.get(primary);
                if (previous == null || now - previous >= 10L) {
                    DENIAL_PULSES.put(primary, now);
                    UralteZauberNetwork
                        .broadcastArcaneLockPulse(event.world, primary.xCoord, primary.yCoord, primary.zCoord);
                }
            }
        }
    }

    @SubscribeEvent
    public void breakBlock(BlockEvent.BreakEvent event) {
        if (!canBreak(OwnerIdentity.of(event.getPlayer()), event.world, event.x, event.y, event.z))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public void placeBlock(BlockEvent.PlaceEvent event) {
        if (!event.world.isRemote)
            for (TileEntity tile : connected(event.world, event.x, event.y, event.z)) UralteZauberNetwork
                .broadcastArcaneLockState(event.world, tile.xCoord, tile.yCoord, tile.zCoord, owner(tile) != null);
    }

    /** Called by the tile mixin before a tile is discarded, clearing position state before replacement. */
    public static void tileInvalidated(TileEntity tile) {
        if (tile == null || tile.getWorldObj() == null) return;
        World world = tile.getWorldObj();
        if (world.isRemote) {
            receiveClientState(world.provider.dimensionId, tile.xCoord, tile.yCoord, tile.zCoord, false);
        } else if (owner(tile) != null) {
            UralteZauberNetwork.broadcastArcaneLockState(world, tile.xCoord, tile.yCoord, tile.zCoord, false);
        }
    }

    @SubscribeEvent
    public void watchChunk(ChunkWatchEvent.Watch event) {
        if (event.player.worldObj.isRemote) return;
        for (Object value : event.player.worldObj
            .getChunkFromChunkCoords(event.chunk.chunkXPos, event.chunk.chunkZPos).chunkTileEntityMap.values()) {
            if (value instanceof TileEntity tile && owner(tile) != null) UralteZauberNetwork
                .sendArcaneLockState(event.player, event.player.dimension, tile.xCoord, tile.yCoord, tile.zCoord, true);
        }
    }

    @SubscribeEvent
    public void unloadChunk(ChunkEvent.Unload event) {
        if (event.world.isRemote)
            clearClientChunk(event.world.provider.dimensionId, event.getChunk().xPosition, event.getChunk().zPosition);
    }

    @SubscribeEvent
    public void unloadWorld(WorldEvent.Unload event) {
        if (event.world.isRemote) clearClientWorld(event.world.provider.dimensionId);
    }

    @SubscribeEvent
    public void explosion(ExplosionEvent.Detonate event) {
        event.getAffectedBlocks()
            .removeIf(
                pos -> connected(event.world, pos.chunkPosX, pos.chunkPosY, pos.chunkPosZ).stream()
                    .anyMatch(tile -> owner(tile) != null));
    }

    private ArcaneLocks() {}
}
