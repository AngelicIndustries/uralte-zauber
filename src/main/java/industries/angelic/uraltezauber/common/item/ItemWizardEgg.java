package industries.angelic.uraltezauber.common.item;

import java.util.List;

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
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.client.render.SpellColours;
import industries.angelic.uraltezauber.common.entity.EntityEvilWizard;
import industries.angelic.uraltezauber.common.entity.EntityWizard;
import industries.angelic.uraltezauber.common.magic.MagicElement;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/**
 * Mod-local spawn eggs avoid reserving two of 1.7's global entity IDs. Damage 0 makes a mage of a random school; 1 and
 * up
 * one of that {@link SpellElement}, by its order plus one. Only evil mages practise necromancy.
 */
public final class ItemWizardEgg extends Item {

    private final boolean hostile;

    ItemWizardEgg(boolean hostile) {
        this.hostile = hostile;
        setUnlocalizedName(hostile ? "uraltezauber.evil_wizard_spawn_egg" : "uraltezauber.wizard_spawn_egg");
        setTextureName("spawn_egg");
        setCreativeTab(CreativeTabs.tabMisc);
        setHasSubtypes(true);
        setMaxDamage(0);
    }

    /** The school this egg's mages belong to, or null for a random one. */
    private SpellElement school(ItemStack egg) {
        int damage = egg.getItemDamage();
        if (damage < 1 || damage > SpellElement.values().length) return null;
        SpellElement school = SpellElement.values()[damage - 1];
        return hostile || school != SpellElement.NECROMANCY ? school : null;
    }

    @Override
    public String getItemStackDisplayName(ItemStack egg) {
        String name = super.getItemStackDisplayName(egg);
        SpellElement school = school(egg);
        return school == null ? name
            : StatCollector.translateToLocalFormatted(
                "item.uraltezauber.wizard_spawn_egg.school",
                name,
                StatCollector.translateToLocal("element.uraltezauber." + school.getSerializedName()));
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        list.add(new ItemStack(item, 1, 0));
        for (SpellElement school : SpellElement.values())
            if (hostile || school != SpellElement.NECROMANCY) list.add(new ItemStack(item, 1, school.ordinal() + 1));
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
        if (pass == 0) return hostile ? 0x290404 : 0x19295e;
        SpellElement school = school(stack);
        if (school == null) return 0xee9312;
        // The school's spots; its lightning takes the colour of lightning spells
        return school == SpellElement.LIGHTNING ? SpellColours.rgb(SpellIds.THUNDERBOLT)
            : SpellColours.rgb(MagicElement.of(school));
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
        SpellElement school = school(egg);
        if (school == null) mage.onSpawnWithEgg(null);
        else mage.equipForSchool(school);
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
