package org.fentanylsolutions.uraltezauber.api.spell.casting;

import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import net.minecraft.util.ResourceLocation;

import org.junit.Test;

public class SpellBehaviorRegistryTest {

    private static final ResourceLocation ID = new ResourceLocation("uraltezauber", "test");

    @Test
    public void registrationIsUniqueAndFreezesAfterPreInit() {
        SpellBehaviorRegistry registry = new SpellBehaviorRegistry();
        SpellBehavior behavior = context -> true;

        registry.register(ID, behavior);

        assertSame(behavior, registry.get(ID));
        assertThrows(IllegalArgumentException.class, () -> registry.register(ID, context -> false));

        registry.freeze();
        assertTrue(registry.isFrozen());
        assertThrows(
            IllegalStateException.class,
            () -> registry.register(new ResourceLocation("uraltezauber", "late"), context -> true));
    }
}
