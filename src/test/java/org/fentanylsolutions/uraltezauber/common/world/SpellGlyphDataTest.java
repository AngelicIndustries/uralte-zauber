package org.fentanylsolutions.uraltezauber.common.world;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.spell.SpellAvailability;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.api.spell.SpellSnapshot;
import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.api.spell.SpellType;
import org.fentanylsolutions.uraltezauber.api.spell.property.SpellProperties;
import org.junit.Test;

public class SpellGlyphDataTest {

    private static final ResourceLocation FIRST = new ResourceLocation("uraltezauber", "first");
    private static final ResourceLocation SECOND = new ResourceLocation("addon", "second");

    @Test
    public void generationIsStableForAWorldAndSpellId() {
        SpellGlyphData first = new SpellGlyphData();
        SpellGlyphData second = new SpellGlyphData();

        assertTrue(first.ensureDefinitions(snapshot(FIRST), 12345L));
        assertTrue(second.ensureDefinitions(snapshot(FIRST), 12345L));

        assertEquals(first.getName(FIRST), second.getName(FIRST));
        assertEquals(first.getDescription(FIRST), second.getDescription(FIRST));
        assertFalse(
            first.getName(FIRST)
                .isEmpty());
        assertFalse(
            first.getDescription(FIRST)
                .isEmpty());
    }

    @Test
    public void addingAddonSpellsDoesNotChangeExistingGlyphs() {
        SpellGlyphData data = new SpellGlyphData();
        data.ensureDefinitions(snapshot(FIRST), 9876L);
        String originalName = data.getName(FIRST);
        String originalDescription = data.getDescription(FIRST);

        assertTrue(data.ensureDefinitions(snapshot(FIRST, SECOND), 9876L));
        assertEquals(originalName, data.getName(FIRST));
        assertEquals(originalDescription, data.getDescription(FIRST));
        assertFalse(
            data.getName(SECOND)
                .isEmpty());
    }

    @Test
    public void nbtRoundTripPreservesStringIdsAndAliases() {
        SpellGlyphData original = new SpellGlyphData();
        original.ensureDefinitions(snapshot(FIRST, SECOND), 42L);
        NBTTagCompound compound = new NBTTagCompound();
        original.writeToNBT(compound);

        SpellGlyphData loaded = new SpellGlyphData();
        loaded.readFromNBT(compound);

        assertEquals(original.getName(FIRST), loaded.getName(FIRST));
        assertEquals(original.getDescription(SECOND), loaded.getDescription(SECOND));
    }

    private static SpellSnapshot snapshot(ResourceLocation... ids) {
        List<SpellDefinition> definitions = new ArrayList<>();
        for (ResourceLocation id : ids) {
            Map<SpellAvailability, Boolean> availability = new EnumMap<>(SpellAvailability.class);
            for (SpellAvailability source : SpellAvailability.values()) {
                availability.put(source, true);
            }
            definitions.add(
                new SpellDefinition(
                    id,
                    id,
                    availability,
                    SpellTier.NOVICE,
                    SpellElement.MAGIC,
                    SpellType.UTILITY,
                    0,
                    0,
                    0,
                    SpellProperties.empty()));
        }
        return SpellSnapshot.create(definitions);
    }
}
