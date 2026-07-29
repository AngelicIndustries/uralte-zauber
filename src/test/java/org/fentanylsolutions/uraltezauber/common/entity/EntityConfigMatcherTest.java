package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.monster.EntityZombie;

import org.junit.Test;

public class EntityConfigMatcherTest {

    @Test
    public void matchesExactEntityName() {
        assertTrue(EntityConfigMatcher.matches("PigZombie", EntityPigZombie.class, new String[] { "PigZombie" }));
        assertFalse(EntityConfigMatcher.matches("PigZombie", EntityPigZombie.class, new String[] { "Zombie" }));
    }

    @Test
    public void matchesFullyQualifiedClassAndSubclasses() {
        assertTrue(
            EntityConfigMatcher
                .matches("PigZombie", EntityPigZombie.class, new String[] { EntityZombie.class.getName() }));
        assertTrue(
            EntityConfigMatcher.matches("PigZombie", EntityPigZombie.class, new String[] { Entity.class.getName() }));
    }

    @Test
    public void ignoresBlankAndUnknownEntries() {
        assertFalse(
            EntityConfigMatcher.matches(
                "PigZombie",
                EntityPigZombie.class,
                new String[] { null, "", "  ", "example.entity.NotLoaded" }));
    }
}
