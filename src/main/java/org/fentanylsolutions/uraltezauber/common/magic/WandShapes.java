package org.fentanylsolutions.uraltezauber.common.magic;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.Constants.NBT;

import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;

/**
 * How each wand had each of its channelled spells tuned, kept on the wand. A wand not tuned for a spell, or reset,
 * casts it at its wielder's sweet spot: the strongest shape that fits both their outflux and what the wand lets
 * through.
 */
public final class WandShapes {

    private static final String TAG = "UralteZauberShapes";

    /** The shape this wand casts the spell with for this player: its tuning, or their sweet spot. */
    public static int[] of(EntityPlayer player, ItemStack wand, ResourceLocation spell) {
        ChannelProfile profile = ChanneledSpells.get(spell);
        if (profile == null) return new int[0];
        int[] tuned = tuned(wand, spell, profile);
        return tuned != null ? tuned : sweetSpot(player, wand, spell, profile);
    }

    /** The wand's own tuning of the spell, or {@code null} when it has none. */
    private static int[] tuned(ItemStack wand, ResourceLocation spell, ChannelProfile profile) {
        NBTTagCompound tag = wand == null || !wand.hasTagCompound() ? null : wand.getTagCompound();
        if (tag == null || !tag.hasKey(TAG, NBT.TAG_COMPOUND)) return null;
        NBTTagCompound shapes = tag.getCompoundTag(TAG);
        String key = spell.toString();
        return shapes.hasKey(key, NBT.TAG_INT_ARRAY) ? profile.clamp(shapes.getIntArray(key)) : null;
    }

    /**
     * The spell's defaults with its sweet-spot stat raised as far as both the player's outflux and this wand let it,
     * or the defaults when that is already too much.
     */
    public static int[] sweetSpot(EntityPlayer player, ItemStack wand, ResourceLocation spell, ChannelProfile profile) {
        int[] shape = profile.defaults();
        int stat = profile.sweetSpotStat();
        MagicStats stats = player == null ? null : MagicStats.get(player);
        SpellDefinition definition = SpellDataManager.current()
            .get(spell);
        if (stat < 0 || stats == null || definition == null) return shape;
        double limit = Math.min(stats.outflux(definition.getElement()), MagicChanneling.wandConductivity(wand));
        int[] best = shape.clone();
        for (int step = shape[stat] + 1; step < profile.stat(stat)
            .steps(); step++) {
            shape[stat] = step;
            if (stats.flowOf(profile, shape, definition.getElement()) > limit * (1 + 1.0E-9)) break;
            best = shape.clone();
        }
        return best;
    }

    public static void remember(ItemStack wand, ResourceLocation spell, int[] steps) {
        ChannelProfile profile = ChanneledSpells.get(spell);
        if (wand == null || profile == null) return;
        if (!wand.hasTagCompound()) wand.setTagCompound(new NBTTagCompound());
        NBTTagCompound tag = wand.getTagCompound();
        if (!tag.hasKey(TAG, NBT.TAG_COMPOUND)) tag.setTag(TAG, new NBTTagCompound());
        tag.getCompoundTag(TAG)
            .setIntArray(spell.toString(), profile.clamp(steps));
    }

    /** Forgets the wand's tuning of the spell, so that it follows its wielder's sweet spot again. */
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
