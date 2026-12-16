package industries.angelic.uraltezauber.common.item;

import net.minecraft.block.BlockDispenser;
import net.minecraft.block.BlockLiquid;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.dispenser.BehaviorDefaultDispenseItem;
import net.minecraft.dispenser.IBlockSource;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Facing;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.common.entity.EntityEvilWizard;
import industries.angelic.uraltezauber.common.entity.EntityWizard;

/** Mod-local spawn eggs avoid reserving two of 1.7's global entity IDs. */
public final class ItemWizardEgg extends Item {

    private final boolean hostile;

    ItemWizardEgg(boolean hostile) {
        this.hostile = hostile;
        setUnlocalizedName(hostile ? "uraltezauber.evil_wizard_spawn_egg" : "uraltezauber.wizard_spawn_egg");
        setTextureName("spawn_egg");
        setCreativeTab(CreativeTabs.tabMisc);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean requiresMultipleRenderPasses() {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamageForRenderPass(int damage, int pass) {
        return Items.spawn_egg.getIconFromDamageForRenderPass(0, pass);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack stack, int pass) {
        if (pass != 0) return 0xee9312;
        return hostile ? 0x290404 : 0x19295e;
    }

    @Override
    public boolean onItemUse(ItemStack egg, EntityPlayer player, World world, int x, int y, int z, int side, float hitX,
        float hitY, float hitZ) {
        if (side < 0 || side > 5) return false;
        double lift = side == 1 && world.getBlock(x, y, z)
            .getRenderType() == 11 ? .5 : 0;
        return use(
            egg,
            player,
            world,
            x + Facing.offsetsXForSide[side],
            y + Facing.offsetsYForSide[side],
            z + Facing.offsetsZForSide[side],
            side,
            lift);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack egg, World world, EntityPlayer player) {
        if (world.isRemote) return egg;
        MovingObjectPosition hit = getMovingObjectPositionFromPlayer(world, player, true);
        if (hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK
            && world.getBlock(hit.blockX, hit.blockY, hit.blockZ) instanceof BlockLiquid)
            use(egg, player, world, hit.blockX, hit.blockY, hit.blockZ, hit.sideHit, 0);
        return egg;
    }

    private boolean use(ItemStack egg, EntityPlayer player, World world, int x, int y, int z, int side, double lift) {
        if (world.isRemote) return true;
        if (!world.canMineBlock(player, x, y, z) || !player.canPlayerEdit(x, y, z, side, egg)) return false;
        if (!spawn(egg, world, x, y + lift, z)) return false;
        if (!player.capabilities.isCreativeMode) egg.stackSize--;
        return true;
    }

    private boolean spawn(ItemStack egg, World world, int x, double y, int z) {
        if (egg.stackSize <= 0 || y < 0 || y + 1.8 > world.getActualHeight()) return false;
        EntityWizard mage = hostile ? new EntityEvilWizard(world) : new EntityWizard(world);
        mage.setLocationAndAngles(x + .5, y, z + .5, world.rand.nextFloat() * 360, 0);
        if (!world.getCollidingBoundingBoxes(mage, mage.boundingBox)
            .isEmpty()) return false;
        mage.rotationYawHead = mage.renderYawOffset = mage.rotationYaw;
        mage.onSpawnWithEgg(null);
        if (egg.hasDisplayName()) mage.setCustomNameTag(egg.getDisplayName());
        if (!world.spawnEntityInWorld(mage)) return false;
        mage.playLivingSound();
        return true;
    }

    void registerDispenser() {
        BlockDispenser.dispenseBehaviorRegistry.putObject(this, new BehaviorDefaultDispenseItem() {

            @Override
            protected ItemStack dispenseStack(IBlockSource source, ItemStack stack) {
                EnumFacing face = BlockDispenser.func_149937_b(source.getBlockMetadata());
                if (spawn(
                    stack,
                    source.getWorld(),
                    source.getXInt() + face.getFrontOffsetX(),
                    source.getYInt() + face.getFrontOffsetY(),
                    source.getZInt() + face.getFrontOffsetZ())) stack.stackSize--;
                return stack;
            }
        });
    }
}
