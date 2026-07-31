package org.fentanylsolutions.uraltezauber.common.block;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.artefact.ArtefactAccess;
import org.fentanylsolutions.uraltezauber.api.transportation.TransportationDestination;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.player.PlayerSpellData;

public final class BlockTransportationStone extends Block {

    BlockTransportationStone() {
        super(Material.rock);
        setBlockName("uraltezauber.transportation_stone");
        setBlockTextureName("uraltezauber:transportation_stone");
        setCreativeTab(CreativeTabs.tabDecorations);
        setHardness(0.3F);
        setLightLevel(0.5F);
        setLightOpacity(0);
        setTickRandomly(true);
        setStepSound(Block.soundTypeStone);
        setBlockBounds(5 / 16F, 0, 5 / 16F, 11 / 16F, 6 / 16F, 11 / 16F);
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
    public boolean isSideSolid(IBlockAccess world, int x, int y, int z, ForgeDirection side) {
        return side == ForgeDirection.DOWN;
    }

    @Override
    public boolean canPlaceBlockAt(World world, int x, int y, int z) {
        return super.canPlaceBlockAt(world, x, y, z) && world.isSideSolid(x, y - 1, z, ForgeDirection.UP);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        super.onNeighborBlockChange(world, x, y, z, neighbor);
        dropIfUnsupported(world, x, y, z);
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        dropIfUnsupported(world, x, y, z);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        ItemStack held = player.getHeldItem();
        if (held == null || !(held.getItem() instanceof WandItem)) {
            return false;
        }

        TransportationCircles.Center centre = TransportationCircles.findComplete(world, x, y, z);
        if (centre != null) {
            if (!world.isRemote) {
                PlayerSpellData data = PlayerSpellData.getOrCreate(player);
                TransportationDestination destination = new TransportationDestination(
                    world.provider.dimensionId,
                    centre.x,
                    centre.y,
                    centre.z);
                if (ArtefactAccess.isActive(player, ModItems.CHARM_TRANSPORTATION)) {
                    boolean alreadyRemembered = data.hasTransportationDestination(destination);
                    TransportationDestination evicted = data.toggleTransportationDestination(destination);
                    sendDestinationMessage(
                        player,
                        alreadyRemembered ? "tile.uraltezauber.transportation_stone.forget"
                            : "tile.uraltezauber.transportation_stone.remember",
                        destination);
                    if (evicted != null) {
                        sendDestinationMessage(player, "tile.uraltezauber.transportation_stone.forget", evicted);
                    }
                } else {
                    data.setTransportationDestination(destination);
                    player.addChatMessage(
                        new ChatComponentTranslation(
                            "tile.uraltezauber.transportation_stone.confirm",
                            new ChatComponentTranslation("spell.uraltezauber.transportation")));
                }
            }
            return true;
        }

        if (world.isRemote) {
            TransportationCircles.Center likely = TransportationCircles.findMostLikely(world, x, y, z);
            if (likely != null) {
                UralteZauber.proxy.spawnTransportationCirclePreview(world, likely.x, likely.y, likely.z);
            }
        } else {
            player.addChatMessage(new ChatComponentTranslation("tile.uraltezauber.transportation_stone.invalid"));
        }
        return true;
    }

    /**
     * Returns whether the supplied location is the unobstructed centre of a
     * complete eight-stone transportation circle.
     */
    public static boolean testForCircle(IBlockAccess world, int centreX, int y, int centreZ) {
        return TransportationCircles.isComplete(world, centreX, y, centreZ);
    }

    private void dropIfUnsupported(World world, int x, int y, int z) {
        if (!world.isSideSolid(x, y - 1, z, ForgeDirection.UP)) {
            dropBlockAsItem(world, x, y, z, world.getBlockMetadata(x, y, z), 0);
            world.setBlockToAir(x, y, z);
        }
    }

    private static void sendDestinationMessage(EntityPlayer player, String translationKey,
        TransportationDestination destination) {
        player.addChatMessage(
            new ChatComponentTranslation(
                translationKey,
                destination.getX(),
                destination.getY(),
                destination.getZ(),
                destination.getDimension()));
    }
}
