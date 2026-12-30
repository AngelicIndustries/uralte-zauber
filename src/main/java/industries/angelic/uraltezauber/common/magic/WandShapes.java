package industries.angelic.uraltezauber.common.magic;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.Constants.NBT;

/**
 * Where each wand has its dial for each of its channelled spells, kept on the wand. A wand whose dial was never turned
 * for a spell, or was reset, casts its weakest form.
 */
public final class WandShapes {

    private static final String TAG = "UralteZauberNotches";

    /** The notch this wand casts the spell at: where its dial was left, or the weakest form. */
    public static int of(ItemStack wand, ResourceLocation spell) {
        NBTTagCompound tag = wand == null || !wand.hasTagCompound() ? null : wand.getTagCompound();
        if (spell == null || tag == null || !tag.hasKey(TAG, NBT.TAG_COMPOUND)) return 0;
        NBTTagCompound notches = tag.getCompoundTag(TAG);
        String key = spell.toString();
        if (!notches.hasKey(key, NBT.TAG_ANY_NUMERIC)) return 0;
        ChannelProfile profile = ChanneledSpells.get(spell);
        return profile == null ? 0 : profile.firstEquivalent(notches.getInteger(key));
    }

    public static void remember(ItemStack wand, ResourceLocation spell, int notch) {
        ChannelProfile profile = ChanneledSpells.get(spell);
        if (wand == null || profile == null) return;
        if (!wand.hasTagCompound()) wand.setTagCompound(new NBTTagCompound());
        NBTTagCompound tag = wand.getTagCompound();
        if (!tag.hasKey(TAG, NBT.TAG_COMPOUND)) tag.setTag(TAG, new NBTTagCompound());
        tag.getCompoundTag(TAG)
            .setInteger(spell.toString(), profile.firstEquivalent(notch));
    }

    /** Turns the wand's dial for the spell back to its weakest form. */
    public static void clear(ItemStack wand, ResourceLocation spell) {
        if (wand == null || !wand.hasTagCompound()
            || !wand.getTagCompound()
                .hasKey(TAG, NBT.TAG_COMPOUND))
            return;
        wand.getTagCompound()
            .getCompoundTag(TAG)
            .removeTag(spell.toString());
    }

    private WandShapes() {}
}
