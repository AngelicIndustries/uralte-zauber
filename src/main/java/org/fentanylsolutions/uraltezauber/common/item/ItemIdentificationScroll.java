package org.fentanylsolutions.uraltezauber.common.item;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.spell.SpellContainerItem;
import org.fentanylsolutions.uraltezauber.api.spell.event.SpellDiscoverEvent;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandCompat;
import org.fentanylsolutions.uraltezauber.common.player.PlayerSpellData;
import org.fentanylsolutions.uraltezauber.common.player.SpellDiscovery;

public final class ItemIdentificationScroll extends Item {

    ItemIdentificationScroll() {
        setMaxStackSize(16);
        setCreativeTab(CreativeTabs.tabMisc);
        setUnlocalizedName("uraltezauber.identification_scroll");
        setTextureName("uraltezauber:identification_scroll");
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) {
            return PlayerHandCompat.markClientInteraction(stack, true);
        }
        PlayerSpellData data = PlayerSpellData.getOrCreate(player);
        int currentSlot = player.inventory.currentItem;
        for (int offset = 1; offset <= 9; offset++) {
            int slot = Math.floorMod(currentSlot + offset, 9);
            ItemStack candidate = player.inventory.getStackInSlot(slot);
            if (candidate == null || !(candidate.getItem() instanceof SpellContainerItem spellContainer)) {
                continue;
            }
            ResourceLocation spellId = spellContainer.getSpellId(candidate);
            if (spellId == null || data.isDiscovered(spellId)) {
                continue;
            }
            if (SpellDiscovery.discover(player, spellId, SpellDiscoverEvent.Source.IDENTIFICATION_SCROLL)) {
                if (!player.capabilities.isCreativeMode) {
                    stack.stackSize--;
                    if (stack.stackSize <= 0) {
                        player.inventory.setInventorySlotContents(currentSlot, null);
                    }
                    player.inventory.markDirty();
                    player.inventoryContainer.detectAndSendChanges();
                }
                return stack;
            }
        }
        player.addChatMessage(
            new net.minecraft.util.ChatComponentTranslation("message.uraltezauber.identification_scroll.nothing"));
        return stack;
    }

    @Override
    public boolean hasEffect(ItemStack stack, int pass) {
        return true;
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.uncommon;
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(StatCollector.translateToLocal("item.uraltezauber.identification_scroll.desc"));
    }
}
