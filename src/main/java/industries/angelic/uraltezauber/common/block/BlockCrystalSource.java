package industries.angelic.uraltezauber.common.block;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.magic.MagicStats;
import industries.angelic.uraltezauber.common.tile.TileEntityRawCrystal;

/** The low three bits are the element. Once opened, a crystal can only yield a shard when broken. */
public abstract class BlockCrystalSource extends Block {

    public static final int TAPPED = 8;

    private final int crystals;

    BlockCrystalSource(Material material, int crystals) {
        super(material);
        this.crystals = crystals;
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        return activate(world, x, y, z, player);
    }

    public static boolean isSource(Block block) {
        return block instanceof BlockCrystalSource || block instanceof BlockCrystalFlower
            || block instanceof BlockManaWell;
    }

    static boolean activate(World world, int x, int y, int z, EntityPlayer player) {
        ItemStack held = player.getHeldItem();
        if (held == null || !(held.getItem() instanceof WandItem) || player.isSneaking()) return false;
        if (!world.isRemote) MagicStats.getOrCreate(player)
            .tapCrystal(x, y, z);
        return true;
    }

    @Override
    public boolean hasTileEntity(int metadata) {
        // Leave natural ore as cheap as stone until the first transfer.
        return (metadata & TAPPED) != 0;
    }

    public int crystalCount() {
        return crystals;
    }

    @Override
    public TileEntity createTileEntity(World world, int metadata) {
        return new TileEntityRawCrystal(crystals);
    }

    @Override
    public Item getItemDropped(int metadata, Random random, int fortune) {
        if ((metadata & TAPPED) != 0) return ModItems.CRYSTAL_SHARD;
        return intactDrop();
    }

    protected Item intactDrop() {
        return ModItems.MAGIC_CRYSTAL;
    }

    @Override
    public int quantityDropped(int metadata, int fortune, Random random) {
        return (metadata & TAPPED) == 0 ? quantityDroppedWithBonus(fortune, random) : 1;
    }

    @Override
    public int damageDropped(int metadata) {
        return (metadata & TAPPED) == 0 ? metadata : 0;
    }

    @Override
    public boolean canSilkHarvest(World world, EntityPlayer player, int x, int y, int z, int metadata) {
        return (metadata & TAPPED) == 0 && super.canSilkHarvest(world, player, x, y, z, metadata);
    }
}
