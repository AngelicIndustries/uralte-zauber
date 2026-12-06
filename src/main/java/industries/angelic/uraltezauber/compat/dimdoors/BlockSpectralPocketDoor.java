package industries.angelic.uraltezauber.compat.dimdoors;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import org.dimdev.dimdoors.DimDoors;
import org.dimdev.dimdoors.blocks.PersonalDimDoor;
import org.dimdev.dimdoors.config.DDProperties;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.UralteZauber;

/**
 * A Personal Dimensional Door of spectral blocks, conjured by Spectral Pocket Door for a while. Whoever walks through
 * it reaches their own personal pocket. When its time is up, its tile entity takes the door and its link away, leaving
 * no rift; the pocket stays.
 */
public final class BlockSpectralPocketDoor extends PersonalDimDoor implements SpectralDoor {

    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public boolean shouldSideBeRendered(net.minecraft.world.IBlockAccess world, int x, int y, int z, int side) {
        // One a sneaking click would let go is drawn by the dispel preview instead, grey and see-through
        if (industries.angelic.uraltezauber.client.render.DispelPreview.hidesFace(x, y, z, side)) return false;
        return super.shouldSideBeRendered(world, x, y, z, side);
    }

    @SideOnly(Side.CLIENT)
    private IIcon clear;

    public BlockSpectralPocketDoor() {
        super(Material.glass, DDProperties.instance());
        setHardness(-1F);
        setResistance(6000000F);
        setLightLevel(0.5F);
        setStepSound(soundTypeGlass);
        setBlockName(UralteZauber.MODID + ".spectral_pocket_door");
    }

    @Override
    public Item getDoorItem() {
        return null;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public ItemStack getPickBlock(MovingObjectPosition target, World world, int x, int y, int z, EntityPlayer player) {
        return null;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        upperTextures = SpectralDoors.half(register, "upper");
        lowerTextures = SpectralDoors.half(register, "lower");
        clear = SpectralDoors.clear(register);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(IBlockAccess world, int x, int y, int z, int side) {
        return SpectralDoors.isSeam(world, x, y, z, side, this) ? clear : super.getIcon(world, x, y, z, side);
    }

    /** Translucent, like a spectral block, and drawn after the portal so the portal shows behind it. */
    @Override
    public int getRenderBlockPass() {
        return 1;
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileEntitySpectralDoor();
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block oldBlock, int oldMeta) {
        SpectralDoors.releaseLink(world, x, y, z, oldMeta);
        super.breakBlock(world, x, y, z, oldBlock, oldMeta);
    }

    /** A pocket first built through this door keeps a lasting Personal Dimensional Door inside. */
    @Override
    public Block getPocketDoor() {
        return DimDoors.personalDimDoor;
    }
}
