package industries.angelic.uraltezauber.common.item;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.common.compat.hand.PlayerHandCompat;
import industries.angelic.uraltezauber.common.gui.JournalContainer;
import industries.angelic.uraltezauber.common.player.GuideEntry;
import industries.angelic.uraltezauber.common.player.PlayerSpellData;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;

/** Each copy opens the reader's own journal, including copies placed on a lectern. */
public final class ItemArcaneJournal extends Item {

    ItemArcaneJournal() {
        setMaxStackSize(1);
        setCreativeTab(CreativeTabs.tabTools);
        setUnlocalizedName("uraltezauber.arcane_journal");
        setTextureName("uraltezauber:arcane_tome");
    }

    public static int tab(ItemStack book) {
        int value = book.hasTagCompound() ? book.getTagCompound()
            .getByte("JournalTab") : 0;
        return value >= 0 && value <= JournalContainer.GUIDE ? value : JournalContainer.STATS;
    }

    public static boolean learned(EntityPlayer player, ResourceLocation spell) {
        PlayerSpellData data = PlayerSpellData.get(player);
        return data != null && data.getJournalSpells()
            .contains(spell)
            && SpellDataManager.current()
                .get(spell) != null;
    }

    public static ResourceLocation preview(ItemStack book, EntityPlayer player) {
        if (tab(book) != JournalContainer.SPELLS) return null;
        String name = book.getTagCompound()
            .getString("JournalSpell");
        if (name.isEmpty()) return null;
        ResourceLocation spell = new ResourceLocation(name);
        return learned(player, spell) ? spell : null;
    }

    public static GuideEntry guide(ItemStack book, EntityPlayer player) {
        if (tab(book) != JournalContainer.GUIDE) return null;
        String key = book.getTagCompound()
            .getString("JournalGuide");
        PlayerSpellData data = PlayerSpellData.get(player);
        if (data == null || key.isEmpty()) return null;
        // A borrowed bookmark must not skip another reader's unread cue or reveal a locked page.
        for (GuideEntry entry : GuideEntry.values()) {
            if (entry.key.equals(key) && data.hasGuideEntry(entry) && !data.unread(entry)) return entry;
        }
        return null;
    }

    public static void mark(ItemStack book, int tab, ResourceLocation spell, GuideEntry entry) {
        if (!book.hasTagCompound()) book.setTagCompound(new NBTTagCompound());
        NBTTagCompound tag = book.getTagCompound();
        tag.setByte("JournalTab", (byte) tab);
        if (entry == null) tag.removeTag("JournalGuide");
        else tag.setString("JournalGuide", entry.key);
        if (spell == null) tag.removeTag("JournalSpell");
        else tag.setString("JournalSpell", spell.toString());
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (!world.isRemote) player.openGui(
            UralteZauber.instance,
            JournalContainer.GUI_ID,
            world,
            PlayerHandCompat.findHand(player, stack)
                .getNetworkId(),
            -1,
            0);
        return PlayerHandCompat.markClientInteraction(stack, world.isRemote);
    }
}
