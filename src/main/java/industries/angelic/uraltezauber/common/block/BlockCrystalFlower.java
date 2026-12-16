package industries.angelic.uraltezauber.common.block;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockBush;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.tile.TileEntityRawCrystal;

public final class BlockCrystalFlower extends BlockBush {

    BlockCrystalFlower() {
        setBlockName("uraltezauber.crystal_flower");
        setBlockTextureName("uraltezauber:crystal_flower");
        setCreativeTab(CreativeTabs.tabDecorations);
        setHardness(0);
        setLightLevel(0.5F);
        setTickRandomly(true);
        setStepSound(Block.soundTypeGrass);
        setBlockBounds(0.3F, 0, 0.3F, 0.7F, 0.6F, 0.7F);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        return BlockCrystalSource.activate(world, x, y, z, player);
    }

    @Override
    public boolean hasTileEntity(int metadata) {
        return (metadata & BlockCrystalSource.TAPPED) != 0;
    }

    @Override
    public TileEntity createTileEntity(World world, int metadata) {
        return new TileEntityRawCrystal();
    }

    @Override
    public Item getItemDropped(int metadata, Random random, int fortune) {
        return hasTileEntity(metadata) ? ModItems.CRYSTAL_SHARD : super.getItemDropped(metadata, random, fortune);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(World world, int x, int y, int z, Random random) {
        if (!random.nextBoolean()) return;
        if (hasTileEntity(world.getBlockMetadata(x, y, z))
            && world.getTileEntity(x, y, z) instanceof TileEntityRawCrystal flower) {
            // The idle twinkle fades faster than the motes being drawn into the wand.
            double mana = flower.fraction();
            if (random.nextDouble() >= mana * mana) return;
        }
        UralteZauber.proxy.spawnCrystalFlowerSparkle(
            world,
            x + random.nextDouble(),
            y + random.nextDouble() / 2 + 0.5,
            z + random.nextDouble(),
            0.5F + random.nextFloat() / 2,
            0.5F + random.nextFloat() / 2,
            0.5F + random.nextFloat() / 2,
            20 + random.nextInt(10));
    }
}
