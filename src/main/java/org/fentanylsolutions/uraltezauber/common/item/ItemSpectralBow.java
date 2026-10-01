package org.fentanylsolutions.uraltezauber.common.item;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.StatBase;
import net.minecraft.stats.StatList;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.ArrowLooseEvent;
import net.minecraftforge.event.entity.player.ArrowNockEvent;

import org.fentanylsolutions.uraltezauber.api.item.ConjuredItem;
import org.fentanylsolutions.uraltezauber.api.item.ConjuredItemData;
import org.fentanylsolutions.uraltezauber.client.render.SpectralItemEffects;
import org.fentanylsolutions.uraltezauber.common.entity.EntityConjuredArrow;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Wizardry's temporary bow with unlimited, non-recoverable spectral arrows. */
public class ItemSpectralBow extends ItemBow implements ConjuredItem {

    public static final int DEFAULT_LIFETIME = 1200;
    public static final int TRANSITION_TICKS = 8;
    private final int defaultLifetime;
    private final String texture;

    @SideOnly(Side.CLIENT)
    private IIcon[] transitionIcons;

    ItemSpectralBow() {
        this("spectral_bow", DEFAULT_LIFETIME);
    }

    protected ItemSpectralBow(String name, int lifetime) {
        defaultLifetime = lifetime;
        texture = "uraltezauber:" + name;
        setMaxDamage(lifetime);
        setCreativeTab(null);
        setUnlocalizedName("uraltezauber." + name);
        setTextureName(texture);
    }

    @Override
    public int getMaxDamage(ItemStack stack) {
        return ConjuredItemData.getDuration(stack, defaultLifetime);
    }

    @Override
    public void onUpdate(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (!ConjuredItemData.isInitialized(stack) && !world.isRemote) {
            ConjuredItemData.ensureInitialized(stack, world.getTotalWorldTime(), defaultLifetime);
        }
        if (!ConjuredItemData.isInitialized(stack)) {
            return;
        }

        if (world.isRemote) {
            stack
                .setItemDamage(ConjuredItemData.getConsumedLifetime(stack, world.getTotalWorldTime(), defaultLifetime));
        }
        if (!world.isRemote && ConjuredItemData.hasExpired(stack, world.getTotalWorldTime(), defaultLifetime)) {
            expire(stack, entity, slot);
        }
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        ArrowNockEvent event = new ArrowNockEvent(player, stack);
        MinecraftForge.EVENT_BUS.post(event);
        if (event.isCanceled()) {
            return event.result;
        }

        // Conjured-item data is authoritative on the server, but may arrive on the client a tick after the item.
        // Refusing to enter the use state on that client tick prevents it from ever sending a bow-release packet.
        if (!ConjuredItemData.isDismissing(stack) && (world.isRemote || (ConjuredItemData.isInitialized(stack)
            && !ConjuredItemData.hasExpired(stack, world.getTotalWorldTime(), defaultLifetime)))) {
            player.setItemInUse(stack, getMaxItemUseDuration(stack));
        }
        return stack;
    }

    @Override
    public void onPlayerStoppedUsing(ItemStack stack, World world, EntityPlayer player, int timeLeft) {
        if (!ConjuredItemData.isInitialized(stack) || ConjuredItemData.isDismissing(stack)
            || ConjuredItemData.hasExpired(stack, world.getTotalWorldTime(), defaultLifetime)) {
            return;
        }

        int charge = getMaxItemUseDuration(stack) - timeLeft;
        ArrowLooseEvent event = new ArrowLooseEvent(player, stack, charge);
        MinecraftForge.EVENT_BUS.post(event);
        if (event.isCanceled()) {
            return;
        }
        if (event.charge < 0) {
            return;
        }
        float power = drawPower(event.charge);
        if (power < 0.1F) {
            return;
        }

        if (!world.isRemote && !fireArrow(stack, world, player, power)) return;

        world.playSoundAtEntity(player, firingSound(), 1, 1 / (itemRand.nextFloat() * 0.4F + 1.2F) + power * 0.5F);
        StatBase useStat = StatList.objectUseStats[Item.getIdFromItem(this)];
        if (useStat != null) {
            player.addStat(useStat, 1);
        }
    }

    protected float drawPower(int charge) {
        return getDrawPower(charge);
    }

    protected String firingSound() {
        return "random.bow";
    }

    protected boolean fireArrow(ItemStack stack, World world, EntityPlayer player, float power) {
        EntityConjuredArrow arrow = new EntityConjuredArrow(world, player, power * 2);
        if (power == 1) {
            arrow.setIsCritical(true);
        }

        int powerLevel = EnchantmentHelper.getEnchantmentLevel(Enchantment.power.effectId, stack);
        if (powerLevel > 0) {
            arrow.setDamage(arrow.getDamage() + powerLevel * 0.5 + 0.5);
        }
        int punchLevel = EnchantmentHelper.getEnchantmentLevel(Enchantment.punch.effectId, stack);
        if (punchLevel > 0) {
            arrow.setKnockbackStrength(punchLevel);
        }
        if (EnchantmentHelper.getEnchantmentLevel(Enchantment.flame.effectId, stack) > 0) {
            arrow.setFire(100);
        }

        arrow.canBePickedUp = 0;
        arrow.setDamage(arrow.getDamage() * ConjuredItemData.getPotency(stack));
        return world.spawnEntityInWorld(arrow);
    }

    static float getDrawPower(int charge) {
        float power = charge / 20F;
        power = (power * power + power * 2) / 3;
        return Math.min(power, 1);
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
            transitionIcons[frame] = register.registerIcon(texture + "_conjuring_" + frame);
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

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ItemStack stack, int pass, EntityPlayer player, ItemStack usingItem, int useRemaining) {
        if (usingItem == stack) {
            int pullStage = pullIconStage(getMaxItemUseDuration(stack) - useRemaining);
            if (pullStage >= 0) {
                return getItemIconForUseDuration(pullStage);
            }
        }
        return getIcon(stack, pass);
    }

    protected int pullIconStage(int ticks) {
        return getPullIconStage(ticks);
    }

    static int getPullIconStage(int elapsedUseTicks) {
        if (elapsedUseTicks >= 18) {
            return 2;
        }
        if (elapsedUseTicks > 13) {
            return 1;
        }
        return elapsedUseTicks > 0 ? 0 : -1;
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
