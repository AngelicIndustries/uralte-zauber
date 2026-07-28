package org.fentanylsolutions.uraltezauber.common.item;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;

import org.fentanylsolutions.uraltezauber.api.spell.SpellAvailability;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spellbook.SpellBookData;
import org.fentanylsolutions.uraltezauber.api.spellbook.SpellBookItem;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;

public final class ItemSpellBook extends Item implements SpellBookItem {

    ItemSpellBook() {
        setMaxStackSize(16);
        setCreativeTab(CreativeTabs.tabMisc);
        setUnlocalizedName("uraltezauber.spell_book");
        setTextureName("minecraft:book_enchanted");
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
        tooltip.add(StatCollector.translateToLocalFormatted("item.uraltezauber.spell_book.spell", spellId));
        SpellDefinition definition = SpellDataManager.current()
            .get(spellId);
        if (definition != null) {
            tooltip.add(
                StatCollector.translateToLocalFormatted(
                    "item.uraltezauber.spell_book.tier",
                    definition.getTier()
                        .getSerializedName()));
        }
    }
}
