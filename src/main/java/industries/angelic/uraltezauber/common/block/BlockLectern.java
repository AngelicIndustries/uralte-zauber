package industries.angelic.uraltezauber.common.block;

import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.common.gui.JournalContainer;
import industries.angelic.uraltezauber.common.gui.LecternContainer;
import industries.angelic.uraltezauber.common.tile.TileEntityLectern;
import industries.angelic.uraltezauber.compat.roguelike.WizardTrial;

public final class BlockLectern extends BlockContainer {

    private static final int POWERED = 4;

    BlockLectern() {
        super(Material.wood);
        setBlockName("uraltezauber.lectern");
        setBlockTextureName("planks_oak");
        setCreativeTab(CreativeTabs.tabDecorations);
        setHardness(2.5F);
        setStepSound(soundTypeWood);
    }

    @Override
    public int getRenderType() {
        return -1;
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addCollisionBoxesToList(World world, int x, int y, int z, AxisAlignedBB mask, List boxes,
        Entity entity) {
        for (AxisAlignedBB part : new AxisAlignedBB[] { AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + .125, z + 1),
            AxisAlignedBB.getBoundingBox(x + .25, y + .125, z + .25, x + .75, y + .875, z + .75),
            AxisAlignedBB.getBoundingBox(x, y + .875, z, x + 1, y + 1, z + 1) }) {
            if (mask.intersectsWith(part)) boxes.add(part);
        }
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileEntityLectern();
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        world.setBlockMetadataWithNotify(x, y, z, MathHelper.floor_double(placer.rotationYaw / 90 + .5) & 3, 2);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        if (!(world.getTileEntity(x, y, z) instanceof TileEntityLectern lectern)) return false;
        if (WizardTrial.use(lectern, player)) return true;
        ItemStack held = player.getHeldItem();
        if (!lectern.hasBook()) {
            if (!TileEntityLectern.accepts(held)) return held != null && held.getItem() instanceof WandItem;
            if (!world.isRemote) {
                lectern.setStack(held);
                if (!player.capabilities.isCreativeMode)
                    player.inventory.decrStackSize(player.inventory.currentItem, 1);
                player.inventory.markDirty();
            }
        } else if (held == null && player.isSneaking()) {
            if (player.capabilities.allowEdit) lectern.takeBook(player);
        } else if (lectern.hasJournal()) {
            // A wand binds the page it is open at; anything else in hand, a sword or a pickaxe, only reads
            if (held != null && held.getItem() instanceof WandItem && lectern.canBind(player, held)) {
                lectern.beginBinding(player, held);
            } else if (!world.isRemote) {
                player.openGui(UralteZauber.instance, JournalContainer.GUI_ID, world, x, y, z);
            }
        } else if (lectern.hasSpell()) {
            if (held != null && held.getItem() instanceof WandItem) lectern.beginBinding(player, held);
            else if (world.isRemote) UralteZauber.proxy.openSpellBook(lectern.getStack());
        } else if (!world.isRemote) {
            player.openGui(UralteZauber.instance, LecternContainer.GUI_ID, world, x, y, z);
        }
        return true;
    }

    @Override
    public void onBlockHarvested(World world, int x, int y, int z, int metadata, EntityPlayer player) {
        if (!world.isRemote && world.getTileEntity(x, y, z) instanceof TileEntityLectern lectern)
            lectern.onBookRemoved(player);
        super.onBlockHarvested(world, x, y, z, metadata, player);
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block old, int metadata) {
        if (!world.isRemote && world.getTileEntity(x, y, z) instanceof TileEntityLectern lectern && lectern.hasBook()) {
            ItemStack book = lectern.getStack();
            lectern.setStack(null);
            world.spawnEntityInWorld(new EntityItem(world, x + .5, y + 1, z + .5, book));
        }
        super.breakBlock(world, x, y, z, old, metadata);
        if ((metadata & POWERED) != 0) world.notifyBlocksOfNeighborChange(x, y - 1, z, this);
    }

    @Override
    public boolean hasComparatorInputOverride() {
        return true;
    }

    @Override
    public int getComparatorInputOverride(World world, int x, int y, int z, int side) {
        return world.getTileEntity(x, y, z) instanceof TileEntityLectern lectern ? lectern.signal() : 0;
    }

    @Override
    public boolean canProvidePower() {
        return true;
    }

    @Override
    public int isProvidingWeakPower(IBlockAccess world, int x, int y, int z, int side) {
        return (world.getBlockMetadata(x, y, z) & POWERED) == 0 ? 0 : 15;
    }

    @Override
    public int isProvidingStrongPower(IBlockAccess world, int x, int y, int z, int side) {
        return side == 1 ? isProvidingWeakPower(world, x, y, z, side) : 0;
    }

    public static void pulse(World world, int x, int y, int z) {
        world.setBlockMetadataWithNotify(x, y, z, world.getBlockMetadata(x, y, z) | POWERED, 3);
        world.notifyBlocksOfNeighborChange(x, y - 1, z, ModBlocks.LECTERN);
        world.scheduleBlockUpdate(x, y, z, ModBlocks.LECTERN, 2);
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        world.setBlockMetadataWithNotify(x, y, z, world.getBlockMetadata(x, y, z) & ~POWERED, 3);
        world.notifyBlocksOfNeighborChange(x, y - 1, z, this);
    }
}
