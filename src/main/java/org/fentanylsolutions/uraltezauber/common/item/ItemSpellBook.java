package org.fentanylsolutions.uraltezauber.common.item;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.SpellAvailability;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.api.spellbook.SpellBookData;
import org.fentanylsolutions.uraltezauber.api.spellbook.SpellBookItem;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandCompat;
import org.fentanylsolutions.uraltezauber.common.player.SpellDiscovery;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.spell.SpellTranslations;
import org.fentanylsolutions.uraltezauber.common.world.SpellGlyphData;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class ItemSpellBook extends Item implements SpellBookItem {

    private static final int DEFAULT_BOOKMARK_COLOR = 0xFFAA44;

    @SideOnly(Side.CLIENT)
    private IIcon bookmarkIcon;

    ItemSpellBook() {
        setMaxStackSize(16);
        setCreativeTab(CreativeTabs.tabMisc);
        setUnlocalizedName("uraltezauber.spell_book");
        setTextureName("uraltezauber:spell_book");
    }

    public ItemStack createStack(ResourceLocation spellId) {
        ItemStack stack = new ItemStack(this);
        SpellBookData.setSpellId(stack, spellId);
        return stack;
    }

    @Override
    public ResourceLocation getSpellId(ItemStack stack) {
        return SpellBookData.getSpellId(stack);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister register) {
        itemIcon = register.registerIcon("uraltezauber:spell_book");
        bookmarkIcon = register.registerIcon("uraltezauber:spell_book_bookmark");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean requiresMultipleRenderPasses() {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ItemStack stack, int pass) {
        return pass == 1 ? bookmarkIcon : itemIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack stack, int pass) {
        if (pass != 1) {
            return 0xFFFFFF;
        }
        ResourceLocation spellId = getSpellId(stack);
        SpellDefinition definition = spellId == null ? null
            : SpellDataManager.current()
                .get(spellId);
        EntityPlayer player = UralteZauber.proxy.getClientPlayer();
        if (spellId != null && !SpellDiscovery.isVisibleTo(player, spellId)) {
            return DEFAULT_BOOKMARK_COLOR;
        }
        return definition == null ? DEFAULT_BOOKMARK_COLOR : elementColor(definition.getElement());
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        ResourceLocation spellId = getSpellId(stack);
        if (spellId == null) {
            return super.getItemStackDisplayName(stack);
        }
        EntityPlayer player = UralteZauber.proxy.getClientPlayer();
        String spellName = SpellDiscovery.isVisibleTo(player, spellId) ? SpellTranslations.displayName(spellId)
            : SpellGlyphData.getClientName(spellId);
        return StatCollector.translateToLocalFormatted("item.uraltezauber.spell_book.bound.name", spellName);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) {
            UralteZauber.proxy.openSpellBook(stack);
        }
        return PlayerHandCompat.markClientInteraction(stack, world.isRemote);
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (SpellDefinition definition : SpellDataManager.current()
            .values()) {
            if (definition.isAvailableFrom(SpellAvailability.BOOK)
                && !WandData.EMPTY_SPELL.equals(definition.getId())) {
                list.add(createStack(definition.getId()));
            }
        }
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        ResourceLocation spellId = getSpellId(stack);
        if (spellId == null) {
            tooltip.add(StatCollector.translateToLocal("item.uraltezauber.spell_book.invalid"));
            return;
        }
        boolean discovered = SpellDiscovery.isVisibleTo(player, spellId);
        tooltip.add(
            StatCollector.translateToLocalFormatted(
                "item.uraltezauber.spell_book.spell",
                discovered ? SpellTranslations.displayName(spellId) : SpellGlyphData.getClientName(spellId)));
        SpellDefinition definition = SpellDataManager.current()
            .get(spellId);
        if (definition != null) {
            tooltip.add(
                StatCollector.translateToLocalFormatted(
                    "item.uraltezauber.spell_book.tier",
                    StatCollector.translateToLocal(
                        "tier.uraltezauber." + definition.getTier()
                            .getSerializedName())));
            if (discovered && advanced) {
                tooltip.add(
                    StatCollector.translateToLocal(
                        "element.uraltezauber." + definition.getElement()
                            .getSerializedName()));
                tooltip.add(
                    StatCollector.translateToLocal(
                        "spell_type.uraltezauber." + definition.getType()
                            .getSerializedName()));
            }
        }
    }

    static int elementColor(SpellElement element) {
        return switch (element) {
            case MAGIC -> 0xAAAAAA;
            case FIRE -> 0xAA0000;
            case ICE -> 0x55FFFF;
            case LIGHTNING -> 0x00AAAA;
            case NECROMANCY -> 0xAA00AA;
            case EARTH -> 0x00AA00;
            case SORCERY -> 0x55FF55;
            case HEALING -> 0xFFFF55;
        };
    }
}
