package org.fentanylsolutions.uraltezauber.common.block;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class ItemBlockTransportationStone extends ItemBlock {

    private IIcon itemIcon;

    public ItemBlockTransportationStone(Block block) {
        super(block);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getSpriteNumber() {
        return 1;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister register) {
        itemIcon = register.registerIcon("uraltezauber:transportation_stone");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int metadata) {
        return itemIcon;
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        return "tile.uraltezauber.transportation_stone";
    }
}
