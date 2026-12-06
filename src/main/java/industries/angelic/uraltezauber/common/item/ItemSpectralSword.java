package industries.angelic.uraltezauber.common.item;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import com.google.common.collect.Multimap;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.api.item.ConjuredItem;
import industries.angelic.uraltezauber.api.item.ConjuredItemData;
import industries.angelic.uraltezauber.client.render.SpectralItemEffects;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Wizardry's temporary iron-strength sword, backed by absolute world time. */
public final class ItemSpectralSword extends ItemSword implements ConjuredItem {

    public static final int DEFAULT_LIFETIME = 1200;
    public static final int TRANSITION_TICKS = 8;

    /** An iron sword's damage, where the spell data gives none. */
    public static final double DEFAULT_DAMAGE = 6;

    @SideOnly(Side.CLIENT)
    private IIcon[] transitionIcons;

    ItemSpectralSword() {
        super(ToolMaterial.IRON);
        setMaxDamage(DEFAULT_LIFETIME);
        setCreativeTab(null);
        setUnlocalizedName("uraltezauber.spectral_sword");
        setTextureName("uraltezauber:spectral_sword");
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
            ConjuredItemData.addUsage(stack, 1);
        }
        return true;
    }

    @Override
    public boolean onBlockDestroyed(ItemStack stack, World world, Block block, int x, int y, int z,
        EntityLivingBase entity) {
        if (!world.isRemote && block.getBlockHardness(world, x, y, z) != 0) {
            ConjuredItemData.addUsage(stack, 2);
        }
        return true;
    }

    @Override
    public Multimap<String, AttributeModifier> getAttributeModifiers(ItemStack stack) {
        Multimap<String, AttributeModifier> modifiers = super.getAttributeModifiers(stack);
        String attribute = SharedMonsterAttributes.attackDamage.getAttributeUnlocalizedName();
        // The spell's damage, grown with the mana the sword was conjured with
        modifiers.removeAll(attribute);
        modifiers.put(
            attribute,
            new AttributeModifier(
                field_111210_e,
                "Weapon modifier",
                configuredDamage() * ConjuredItemData.getPotency(stack),
                0));
        return modifiers;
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
            transitionIcons[frame] = register.registerIcon("uraltezauber:spectral_sword_conjuring_" + frame);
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

    @SideOnly(Side.CLIENT)
    private IIcon getAnimatedIcon(ItemStack stack) {
        int frame = ConjuredItemData.getAnimationFrame(stack.getItemDamage(), getMaxDamage(stack), TRANSITION_TICKS);
        return frame < 0 || transitionIcons == null ? itemIcon : transitionIcons[frame];
    }

    private static double configuredDamage() {
        try {
            return SpellDataManager.current()
                .require(SpellIds.CONJURE_SWORD)
                .getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE);
        } catch (IllegalStateException ignored) {
            return DEFAULT_DAMAGE;
        }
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
