package org.fentanylsolutions.uraltezauber.testutil;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.profiler.Profiler;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.common.util.ForgeDirection;

/** Tiny, chunk-free block fixture with real neighbour/break callbacks and tile creation. */
public final class BlockSpellTestWorld extends World {

    public static final Block AIR = new Block(Material.air) {

        @Override
        public boolean isAir(net.minecraft.world.IBlockAccess world, int x, int y, int z) {
            return true;
        }

        @Override
        public boolean isOpaqueCube() {
            return false;
        }

        @Override
        public boolean isNormalCube() {
            return false;
        }

        @Override
        public boolean isReplaceable(net.minecraft.world.IBlockAccess world, int x, int y, int z) {
            return true;
        }
    };
    public static final Block STONE = new Block(Material.rock) {};
    private final Map<String, Block> blocks = new HashMap<>();
    private final Map<String, Integer> metadata = new HashMap<>();
    private final Map<String, TileEntity> tiles = new HashMap<>();
    public long time;

    @Override
    public java.util.List getEntitiesWithinAABB(Class type, net.minecraft.util.AxisAlignedBB bounds) {
        var result = new java.util.ArrayList<Entity>();
        for (Object object : loadedEntityList)
            if (object instanceof Entity entity && type.isInstance(entity) && entity.boundingBox.intersectsWith(bounds))
                result.add(entity);
        return result;
    }

    @Override
    public void updateEntity(Entity entity) {
        entity.ticksExisted++;
        entity.onUpdate();
    }

    public BlockSpellTestWorld() {
        super(
            null,
            "block-spell-test",
            WorldProvider.getProviderForDimension(0),
            new WorldSettings(0, WorldSettings.GameType.SURVIVAL, false, false, WorldType.DEFAULT),
            new Profiler());
    }

    private static String key(int x, int y, int z) {
        return x + "," + y + "," + z;
    }

    @Override
    public long getTotalWorldTime() {
        return time;
    }

    @Override
    public boolean blockExists(int x, int y, int z) {
        return y >= 0 && y < 256;
    }

    @Override
    public Block getBlock(int x, int y, int z) {
        return blocks.getOrDefault(key(x, y, z), AIR);
    }

    @Override
    public int getBlockMetadata(int x, int y, int z) {
        return metadata.getOrDefault(key(x, y, z), 0);
    }

    @Override
    public TileEntity getTileEntity(int x, int y, int z) {
        return tiles.get(key(x, y, z));
    }

    @Override
    public void removeTileEntity(int x, int y, int z) {
        tiles.remove(key(x, y, z));
    }

    @Override
    public boolean isAirBlock(int x, int y, int z) {
        return getBlock(x, y, z) == AIR;
    }

    @Override
    public boolean isSideSolid(int x, int y, int z, ForgeDirection side, boolean fallback) {
        return blockExists(x, y, z) ? getBlock(x, y, z).isSideSolid(this, x, y, z, side) : fallback;
    }

    @Override
    public boolean setBlock(int x, int y, int z, Block block, int meta, int flags) {
        if (block == null || block.getMaterial() == Material.air) block = AIR;
        Block old = getBlock(x, y, z);
        int oldMeta = getBlockMetadata(x, y, z);
        blocks.put(key(x, y, z), block);
        metadata.put(key(x, y, z), meta);
        if (old != block) {
            tiles.remove(key(x, y, z));
            old.breakBlock(this, x, y, z, old, oldMeta);
            if (block.hasTileEntity(meta)) {
                TileEntity tile = block.createTileEntity(this, meta);
                if (tile != null) {
                    tile.setWorldObj(this);
                    tile.xCoord = x;
                    tile.yCoord = y;
                    tile.zCoord = z;
                    tiles.put(key(x, y, z), tile);
                }
            }
        }
        if ((flags & 1) != 0) {
            int[][] directions = { { 1, 0, 0 }, { -1, 0, 0 }, { 0, 1, 0 }, { 0, -1, 0 }, { 0, 0, 1 }, { 0, 0, -1 } };
            for (int[] d : directions)
                getBlock(x + d[0], y + d[1], z + d[2]).onNeighborBlockChange(this, x + d[0], y + d[1], z + d[2], block);
        }
        return true;
    }

    @Override
    public boolean setBlockToAir(int x, int y, int z) {
        return setBlock(x, y, z, AIR, 0, 3);
    }

    @Override
    public boolean func_147480_a(int x, int y, int z, boolean drops) {
        return setBlockToAir(x, y, z);
    }

    @Override
    public boolean setBlockMetadataWithNotify(int x, int y, int z, int meta, int flags) {
        metadata.put(key(x, y, z), meta);
        return true;
    }

    @Override
    public void markBlockForUpdate(int x, int y, int z) {}

    @Override
    public boolean func_147451_t(int x, int y, int z) {
        return true;
    }

    @Override
    public void markTileEntityChunkModified(int x, int y, int z, TileEntity tile) {}

    @Override
    public void func_147453_f(int x, int y, int z, Block block) {}

    @Override
    public void playSoundAtEntity(Entity entity, String sound, float volume, float pitch) {}

    @Override
    public void setEntityState(Entity entity, byte state) {}

    @Override
    protected IChunkProvider createChunkProvider() {
        return null;
    }

    @Override
    protected int func_152379_p() {
        return 0;
    }

    @Override
    public Entity getEntityByID(int id) {
        return null;
    }
}
