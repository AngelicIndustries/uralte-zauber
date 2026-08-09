package org.fentanylsolutions.uraltezauber.common.item;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.scroll.SpellScrollData;
import org.fentanylsolutions.uraltezauber.api.scroll.SpellScrollItem;
import org.fentanylsolutions.uraltezauber.api.spell.SpellAvailability;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastResult;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.common.casting.SpellCasting;
import org.fentanylsolutions.uraltezauber.common.clairvoyance.ClairvoyanceTargeting;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandCompat;
import org.fentanylsolutions.uraltezauber.common.player.SpellDiscovery;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.common.spell.SpellTranslations;
import org.fentanylsolutions.uraltezauber.common.world.SpellGlyphData;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class ItemSpellScroll extends Item implements SpellScrollItem {

    public static final int CASTING_TIME = 120;

    ItemSpellScroll() {
        setMaxStackSize(16);
        setCreativeTab(CreativeTabs.tabMisc);
        setUnlocalizedName("uraltezauber.spell_scroll");
        setTextureName("uraltezauber:scroll");
    }

    public ItemStack createStack(ResourceLocation spellId) {
        ItemStack stack = new ItemStack(this);
        SpellScrollData.setSpellId(stack, spellId);
        return stack;
    }

    @Override
    public ResourceLocation getSpellId(ItemStack stack) {
        return SpellScrollData.getSpellId(stack);
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        ResourceLocation spellId = getSpellId(stack);
        if (spellId == null) {
            return StatCollector.translateToLocal("item.uraltezauber.spell_scroll.invalid.name");
        }
        EntityPlayer player = UralteZauber.proxy.getClientPlayer();
        boolean discovered = SpellDiscovery.isVisibleTo(player, spellId);
        String spellName = discovered ? SpellTranslations.displayName(spellId) : SpellGlyphData.getClientName(spellId);
        String key = discovered ? "item.uraltezauber.spell_scroll.bound.name"
            : "item.uraltezauber.spell_scroll.unknown.name";
        return StatCollector.translateToLocalFormatted(key, spellName);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        boolean continuous = SpellCasting.isContinuousScrollCast(stack);
        if (continuous) {
            if (world.isRemote) {
                player.setItemInUse(stack, getMaxItemUseDuration(stack));
            } else if (player instanceof EntityPlayerMP serverPlayer) {
                SpellCastResult result = SpellCasting.beginContinuousHeldScroll(serverPlayer, stack);
                if (result.isSuccess()) {
                    player.setItemInUse(stack, getMaxItemUseDuration(stack));
                } else if (result.shouldNotifyPlayer()) {
                    sendFailure(player, result);
                }
            }
        } else if (!world.isRemote && player instanceof EntityPlayerMP serverPlayer) {
            SpellCastResult result = SpellCasting.castHeldScroll(serverPlayer, stack);
            if (result.shouldNotifyPlayer()) {
                sendFailure(player, result);
            }
        }
        return !continuous ? PlayerHandCompat.markClientInteraction(stack, world.isRemote) : stack;
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        return player.isSneaking() && SpellIds.CLAIRVOYANCE.equals(getSpellId(stack))
            && ClairvoyanceTargeting.remember(player, world, x, y, z, side);
    }

    @Override
    public void onUsingTick(ItemStack stack, EntityPlayer player, int count) {
        if (!player.worldObj.isRemote && player instanceof EntityPlayerMP serverPlayer) {
            SpellCasting.tickContinuousHeldScroll(serverPlayer, stack);
        }
    }

    @Override
    public void onPlayerStoppedUsing(ItemStack stack, World world, EntityPlayer player, int timeLeft) {
        if (!world.isRemote && player instanceof EntityPlayerMP serverPlayer) {
            SpellCasting.stopContinuousHeldScroll(serverPlayer);
        }
    }

    @Override
    public ItemStack onEaten(ItemStack stack, World world, EntityPlayer player) {
        if (!world.isRemote && player instanceof EntityPlayerMP serverPlayer) {
            SpellCasting.stopContinuousHeldScroll(serverPlayer);
        }
        return stack.stackSize <= 0 ? null : stack;
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return SpellIds.SHIELD.equals(getSpellId(stack)) ? EnumAction.block : EnumAction.none;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return CASTING_TIME;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean hasEffect(ItemStack stack, int pass) {
        return true;
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (SpellDefinition definition : SpellDataManager.current()
            .values()) {
            if (definition.isAvailableFrom(SpellAvailability.SCROLL)
                && !WandData.EMPTY_SPELL.equals(definition.getId())) {
                list.add(createStack(definition.getId()));
            }
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        ResourceLocation spellId = getSpellId(stack);
        SpellDefinition definition = spellId == null ? null
            : SpellDataManager.current()
                .get(spellId);
        if (definition == null) {
            tooltip.add(StatCollector.translateToLocal("item.uraltezauber.spell_scroll.invalid"));
            return;
        }
        boolean discovered = SpellDiscovery.isVisibleTo(player, spellId);
        if (discovered && advanced) {
            tooltip.add(
                StatCollector.translateToLocal(
                    "tier.uraltezauber." + definition.getTier()
                        .getSerializedName()));
            tooltip.add(
                StatCollector.translateToLocal(
                    "element.uraltezauber." + definition.getElement()
                        .getSerializedName()));
            tooltip.add(
                StatCollector.translateToLocal(
                    "spell_type.uraltezauber." + definition.getType()
                        .getSerializedName()));
        }
        tooltip.add(StatCollector.translateToLocal("item.uraltezauber.spell_scroll.desc"));
    }

    private static void sendFailure(EntityPlayer player, SpellCastResult result) {
        player.addChatMessage(new ChatComponentTranslation("message.uraltezauber.cast." + result.getSerializedName()));
    }
}
