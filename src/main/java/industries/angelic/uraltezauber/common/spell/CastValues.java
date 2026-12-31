package industries.angelic.uraltezauber.common.spell;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;

import industries.angelic.uraltezauber.api.spell.ResolvedSpellProfile;
import industries.angelic.uraltezauber.api.spell.property.SpellProperties;
import industries.angelic.uraltezauber.api.spell.property.SpellPropertyKey;

/**
 * The values a cast gave what it made, kept with it: the burn a Fireskin deals, the Frost a Frost Axe lays. What the
 * effect does later then follows the mana poured into that cast, not the spell's weakest form.
 */
public final class CastValues {

    private static final String TAG = "uraltezauber:cast";

    /** Keeps the cast's value of each of {@code keys} the spell has with the creature it was laid on. */
    public static void keep(EntityLivingBase target, ResolvedSpellProfile profile, SpellPropertyKey<?>... keys) {
        NBTTagCompound all = target.getEntityData()
            .getCompoundTag(TAG);
        NBTTagCompound spell = new NBTTagCompound();
        write(spell, profile, keys);
        all.setTag(
            profile.getDefinition()
                .getId()
                .toString(),
            spell);
        target.getEntityData()
            .setTag(TAG, all);
    }

    /** Keeps the cast's value of each of {@code keys} the spell has with the item it conjured. */
    public static void keep(ItemStack stack, ResolvedSpellProfile profile, SpellPropertyKey<?>... keys) {
        if (stack.stackTagCompound == null) stack.stackTagCompound = new NBTTagCompound();
        NBTTagCompound values = new NBTTagCompound();
        write(values, profile, keys);
        stack.stackTagCompound.setTag(TAG, values);
    }

    /** The value of {@code key} the cast of {@code spell} gave this creature, or the spell's own if none did. */
    public static double of(EntityLivingBase target, ResourceLocation spell, SpellPropertyKey<?> key) {
        NBTTagCompound all = target.getEntityData()
            .getCompoundTag(TAG);
        return read(all.getCompoundTag(spell.toString()), spell, key);
    }

    /** The value of {@code key} the cast of {@code spell} gave this item, or the spell's own if none did. */
    public static double of(ItemStack stack, ResourceLocation spell, SpellPropertyKey<?> key) {
        NBTTagCompound values = stack.stackTagCompound == null ? new NBTTagCompound()
            : stack.stackTagCompound.getCompoundTag(TAG);
        return read(values, spell, key);
    }

    private static void write(NBTTagCompound into, ResolvedSpellProfile profile, SpellPropertyKey<?>... keys) {
        SpellProperties base = profile.getDefinition()
            .getBaseProperties();
        for (SpellPropertyKey<?> key : keys)
            if (base.contains(key) && profile.base(key) instanceof Number value) into.setDouble(
                key.getId()
                    .toString(),
                value.doubleValue());
    }

    private static double read(NBTTagCompound from, ResourceLocation spell, SpellPropertyKey<?> key) {
        String name = key.getId()
            .toString();
        if (from.hasKey(name)) return from.getDouble(name);
        Object weakest = SpellDataManager.current()
            .require(spell)
            .getBaseProperties()
            .require(key);
        return weakest instanceof Number number ? number.doubleValue() : 0;
    }

    private CastValues() {}
}
