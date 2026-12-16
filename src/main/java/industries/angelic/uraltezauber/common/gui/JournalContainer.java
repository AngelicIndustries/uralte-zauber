package industries.angelic.uraltezauber.common.gui;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.common.compat.hand.CastingHand;
import industries.angelic.uraltezauber.common.compat.hand.PlayerHandCompat;
import industries.angelic.uraltezauber.common.item.ItemArcaneJournal;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.player.GuideEntry;
import industries.angelic.uraltezauber.common.player.PlayerSpellData;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;
import industries.angelic.uraltezauber.common.tile.TileEntityLectern;

/** A page selection belongs to the journal that was opened, never to a client-supplied location. */
public final class JournalContainer extends Container {

    public static final int GUI_ID = 3;
    public static final int STATS = 0, LOG = 1, SPELLS = 2, GUIDE = 3;
    private static final int FIRST_GUIDE = GUIDE + 1;
    private static final GuideEntry[] ENTRIES = GuideEntry.values();
    private static final int FIRST_SPELL = FIRST_GUIDE + ENTRIES.length;
    private final TileEntityLectern lectern;
    private final CastingHand hand;
    private final List<ResourceLocation> spells = new ArrayList<>();
    private final ItemStack book;
    private int prefix;

    public static JournalContainer at(EntityPlayer player, World world, int x, int y, int z) {
        if (y == -1) {
            CastingHand hand = CastingHand.fromNetworkId(x);
            ItemStack held = hand == null ? null : PlayerHandCompat.getItem(player, hand);
            return held != null && held.getItem() == ModItems.ARCANE_JOURNAL ? new JournalContainer(held, hand, null)
                : null;
        }
        if (world.getTileEntity(x, y, z) instanceof TileEntityLectern tile && tile.hasJournal()) {
            return new JournalContainer(tile.getStack(), null, tile);
        }
        return null;
    }

    private JournalContainer(ItemStack book, CastingHand hand, TileEntityLectern lectern) {
        this.book = book.copy();
        this.hand = hand;
        this.lectern = lectern;
        // Both peers have the same canonical spell order, regardless of translation and search filters.
        for (var spell : SpellDataManager.current()
            .values()) spells.add(spell.getId());
    }

    public int tab() {
        return ItemArcaneJournal.tab(book);
    }

    public ResourceLocation preview(EntityPlayer player) {
        return ItemArcaneJournal.preview(book, player);
    }

    public GuideEntry guide(EntityPlayer player) {
        return ItemArcaneJournal.guide(book, player);
    }

    public static int guideButton(GuideEntry entry) {
        return FIRST_GUIDE + entry.ordinal();
    }

    public int button(ResourceLocation id) {
        int index = spells.indexOf(id);
        return index < 0 ? SPELLS : FIRST_SPELL + index;
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        if (lectern == null) return ItemStack.areItemStacksEqual(book, PlayerHandCompat.getItem(player, hand));
        return !lectern.isInvalid() && player.worldObj == lectern.getWorldObj()
            && player.getDistanceSq(lectern.xCoord + .5, lectern.yCoord + .5, lectern.zCoord + .5) <= 64
            && ItemStack.areItemStacksEqual(book, lectern.getStack());
    }

    @Override
    public boolean enchantItem(EntityPlayer player, int button) {
        if (player.worldObj.isRemote || !canInteractWith(player)) return false;
        // Vanilla sends one signed byte per button. A negative byte carries seven high bits for larger registries.
        if (button < 0) {
            prefix = (button & 127) << 7;
            return true;
        }
        int action = prefix | button;
        prefix = 0;
        if (action >= FIRST_SPELL + spells.size() || lectern != null && lectern.busy()) return false;
        ResourceLocation spell = action < FIRST_SPELL ? null : spells.get(action - FIRST_SPELL);
        if (spell != null && !ItemArcaneJournal.learned(player, spell)) return false;
        GuideEntry entry = action >= FIRST_GUIDE && action < FIRST_SPELL ? ENTRIES[action - FIRST_GUIDE] : null;
        if (entry != null) {
            PlayerSpellData data = PlayerSpellData.getOrCreate(player);
            if (!data.hasGuideEntry(entry)) return false;
            data.readGuideEntry(entry);
        }
        ItemArcaneJournal.mark(book, spell != null ? SPELLS : entry != null ? GUIDE : action, spell, entry);
        if (lectern != null) lectern.setStack(book);
        else {
            PlayerHandCompat.getItem(player, hand)
                .setTagCompound(
                    (NBTTagCompound) book.getTagCompound()
                        .copy());
            player.inventory.markDirty();
            player.inventoryContainer.detectAndSendChanges();
        }
        return true;
    }

    @Override
    public ItemStack slotClick(int slot, int button, int mode, EntityPlayer player) {
        return null;
    }
}
