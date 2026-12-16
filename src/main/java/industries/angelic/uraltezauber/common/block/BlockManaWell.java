package industries.angelic.uraltezauber.common.block;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.Explosion;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.common.effect.ModPotions;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.common.tile.TileEntityManaWell;

public final class BlockManaWell extends Block {

    public static final ResourceLocation BURST = SpellIds.parse("mana_well_burst");

    BlockManaWell() {
        super(Material.rock);
        setBlockName("uraltezauber.mana_well");
        setBlockTextureName("stonebrick");
        setCreativeTab(CreativeTabs.tabBlock);
        setHardness(3);
        setResistance(5);
        setStepSound(soundTypeStone);
        setHarvestLevel("pickaxe", 1);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return Blocks.stonebrick.getIcon(side, 0);
    }

    @Override
    public boolean hasTileEntity(int metadata) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, int metadata) {
        return new TileEntityManaWell();
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        return BlockCrystalSource.activate(world, x, y, z, player);
    }

    @Override
    public int quantityDropped(Random random) {
        return 0;
    }

    @Override
    protected boolean canSilkHarvest() {
        return false;
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block old, int metadata) {
        double fill = !world.isRemote && world.getTileEntity(x, y, z) instanceof TileEntityManaWell well
            ? well.fraction()
            : 0;
        super.breakBlock(world, x, y, z, old, metadata);
        if (fill > 0) burst(world, x + .5, y + .5, z + .5, fill);
    }

    private static void burst(World world, double x, double y, double z, double fill) {
        float power = (float) (4 * fill);
        Explosion blast = world.newExplosion(null, x, y, z, power, false, true);
        if (blast.affectedBlockPositions.isEmpty()) return; // Cancelled by Forge.
        UralteZauberNetwork.sendSpellAreaEffect(BURST, world, x, y, z, power);
        if (ModPotions.arcaneJammer == null) return;
        double r = power * 2;
        AxisAlignedBB area = AxisAlignedBB.getBoundingBox(x - r, y - r, z - r, x + r, y + r, z + r);
        for (Object entity : world.getEntitiesWithinAABB(EntityLivingBase.class, area)) {
            EntityLivingBase living = (EntityLivingBase) entity;
            if (!living.isEntityAlive() || living.getDistanceSq(x, y, z) > r * r
                || living instanceof EntityPlayer player && player.capabilities.disableDamage) continue;
            living.addPotionEffect(new PotionEffect(ModPotions.arcaneJammer.id, Math.max(1, (int) (100 * fill)), 0));
        }
    }
}
