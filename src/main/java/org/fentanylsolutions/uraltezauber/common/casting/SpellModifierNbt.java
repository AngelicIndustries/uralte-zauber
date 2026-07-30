package org.fentanylsolutions.uraltezauber.common.casting;

import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifierKey;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

/**
 * Strict command-NBT decoder for multiplicative spell modifier channels.
 */
public final class SpellModifierNbt {

    public static SpellModifiers decode(NBTTagCompound tag, double maximumMultiplier) {
        if (!Double.isFinite(maximumMultiplier) || maximumMultiplier < 0) {
            throw new IllegalArgumentException("Maximum command multiplier must be finite and non-negative");
        }
        if (tag.func_150296_c()
            .size() > ContinuousSpellSession.MAX_PERSISTED_MODIFIERS) {
            throw new IllegalArgumentException("Too many spell modifiers");
        }

        SpellModifiers.Builder builder = SpellModifiers.builder();
        for (String key : tag.func_150296_c()) {
            NBTBase valueTag = tag.getTag(key);
            byte type = valueTag == null ? 0 : valueTag.getId();
            if (type < 1 || type > 6) {
                throw new IllegalArgumentException("Spell modifier values must be numeric: " + key);
            }
            double value = tag.getDouble(key);
            if (!Double.isFinite(value) || value < 0 || value > maximumMultiplier) {
                throw new IllegalArgumentException("Spell modifier is outside the configured range: " + key);
            }
            ResourceLocation id = SpellIds.parse(key);
            builder.multiply(new SpellModifierKey(id), value);
        }
        return builder.build();
    }

    private SpellModifierNbt() {}
}
