package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ConfiguredFluidMatcherTest {

    @Test
    public void matchesTrimmedCaseInsensitiveForgeFluidNames() {
        assertTrue(ConfiguredFluidMatcher.matches("water", new String[] { " WATER " }));
        assertTrue(ConfiguredFluidMatcher.matches("modid:liquid_magic", new String[] { "modid:liquid_magic" }));
        assertFalse(ConfiguredFluidMatcher.matches("lava", new String[] { "water" }));
        assertFalse(ConfiguredFluidMatcher.matches("water", new String[] { null, " " }));
    }
}
