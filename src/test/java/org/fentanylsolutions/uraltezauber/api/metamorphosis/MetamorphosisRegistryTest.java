package org.fentanylsolutions.uraltezauber.api.metamorphosis;

import static org.junit.Assert.assertTrue;

import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.util.ResourceLocation;

import org.junit.Test;

public class MetamorphosisRegistryTest {

    @Test
    public void cyclesForwardAndBackwardUsingExactClasses() {
        MetamorphosisRegistry.registerClassCycle(
            new ResourceLocation("test", "metamorphosis_animals"),
            EntityPig.class,
            EntityCow.class,
            EntityChicken.class);

        assertTrue(
            MetamorphosisRegistry.resolve(new EntityPig(null), false)
                .matches(new EntityCow(null)));
        assertTrue(
            MetamorphosisRegistry.resolve(new EntityPig(null), true)
                .matches(new EntityChicken(null)));
    }
}
