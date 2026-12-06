package industries.angelic.uraltezauber.common.item;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemPickaxe;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.api.item.ConjuredItem;
import industries.angelic.uraltezauber.api.item.ConjuredItemData;
import industries.angelic.uraltezauber.client.render.SpectralItemEffects;

/** Wizardry's temporary iron-strength pickaxe, including potency-scaled mining and harvest tiers. */
public final class ItemSpectralPickaxe extends ItemPickaxe implements ConjuredItem {

    /** Potency that buys one more tool level, as the mana poured into the pickaxe grows it. */
    public static final double POTENCY_PER_LEVEL = 0.4;

    public static final int DEFAULT_LIFETIME = 1200;
    public static final int TRANSITION_TICKS = 8;

    @SideOnly(Side.CLIENT)
    private IIcon[] transitionIcons;

    ItemSpectralPickaxe() {
        super(ToolMaterial.IRON);
        setMaxDamage(DEFAULT_LIFETIME);
        setCreativeTab(null);
        setUnlocalizedName("uraltezauber.spectral_pickaxe");
        setTextureName("uraltezauber:spectral_pickaxe");
    }

    @Override
    public int getMaxDamage(ItemStack stack) {
        return ConjuredItemData.getDuration(stack, DEFAULT_LIFETIME);
    }

    @Override
    public void onUpdate(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (!ConjuredItemData.isInitialized(stack) && !world.isRemote) {
            ConjuredItemData.ensureInitialized(stack, world.getTotalWorldTime(), DEFAULT_LIFETIME);
        }
        if (!ConjuredItemData.isInitialized(stack)) {
            return;
        }

        if (world.isRemote) {
            stack.setItemDamage(
                ConjuredItemData.getConsumedLifetime(stack, world.getTotalWorldTime(), DEFAULT_LIFETIME));
        }
        if (!world.isRemote && ConjuredItemData.hasExpired(stack, world.getTotalWorldTime(), DEFAULT_LIFETIME)) {
            expire(stack, entity, slot);
        }
    }

    @Override
    public boolean hitEntity(ItemStack stack, EntityLivingBase target, EntityLivingBase attacker) {
        if (!attacker.worldObj.isRemote) {
            ConjuredItemData.addUsage(stack, 2);
        }
        return true;
    }

    @Override
    public boolean onBlockDestroyed(ItemStack stack, World world, Block block, int x, int y, int z,
        EntityLivingBase entity) {
        if (!world.isRemote && block.getBlockHardness(world, x, y, z) != 0) {
            ConjuredItemData.addUsage(stack, 1);
        }
        return true;
    }

    @Override
    public float func_150893_a(ItemStack stack, Block block) {
        return scaleMiningSpeed(super.func_150893_a(stack, block), stack);
    }

    @Override
    public float getDigSpeed(ItemStack stack, Block block, int metadata) {
        float speed = super.getDigSpeed(stack, block, metadata);
        return ForgeHooks.isToolEffective(stack, block, metadata) ? scaleMiningSpeed(speed, stack) : speed;
    }

    @Override
    public int getHarvestLevel(ItemStack stack, String toolClass) {
        return super.getHarvestLevel(stack, toolClass)
            + (int) ((ConjuredItemData.getPotency(stack) - 1) / POTENCY_PER_LEVEL + 1.0E-6);
    }

    @Override
    public boolean getIsRepairable(ItemStack stack, ItemStack material) {
        return false;
    }

    @Override
    public int getItemEnchantability() {
        return 0;
    }

    @Override
    public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
        return false;
    }

    @Override
    public boolean onDroppedByPlayer(ItemStack stack, EntityPlayer player) {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean hasEffect(ItemStack stack, int pass) {
        return !SpectralItemEffects.suppressesVanillaGlint(stack);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister register) {
        super.registerIcons(register);
        transitionIcons = new IIcon[TRANSITION_TICKS];
        for (int frame = 0; frame < TRANSITION_TICKS; frame++) {
            transitionIcons[frame] = register.registerIcon("uraltezauber:spectral_pickaxe_conjuring_" + frame);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconIndex(ItemStack stack) {
        return getAnimatedIcon(stack);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ItemStack stack, int pass) {
        return getAnimatedIcon(stack);
    }

    private static float scaleMiningSpeed(float speed, ItemStack stack) {
        return speed > 1 ? (float) (speed * ConjuredItemData.getPotency(stack)) : speed;
    }

    @SideOnly(Side.CLIENT)
    private IIcon getAnimatedIcon(ItemStack stack) {
        int frame = ConjuredItemData.getAnimationFrame(stack.getItemDamage(), getMaxDamage(stack), TRANSITION_TICKS);
        return frame < 0 || transitionIcons == null ? itemIcon : transitionIcons[frame];
    }

    private static void expire(ItemStack stack, Entity entity, int slot) {
        stack.stackSize = 0;
        if (entity instanceof EntityPlayer player && slot >= 0
            && slot < player.inventory.mainInventory.length
            && player.inventory.mainInventory[slot] == stack) {
            player.inventory.mainInventory[slot] = null;
            player.inventory.markDirty();
        }
    }
}
