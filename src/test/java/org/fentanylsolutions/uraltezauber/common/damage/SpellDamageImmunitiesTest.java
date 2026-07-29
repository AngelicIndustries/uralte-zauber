package org.fentanylsolutions.uraltezauber.common.damage;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.monster.EntitySnowman;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.junit.Test;

public class SpellDamageImmunitiesTest {

    @Test
    public void includesOfficialVanillaFrostImmunity() {
        assertTrue(SpellDamageImmunities.isImmune(SpellDamageType.FROST, new EntitySnowman((World) null)));
        assertFalse(SpellDamageImmunities.isImmune(SpellDamageType.FROST, new EntityZombie((World) null)));
    }

    @Test
    public void fireImmunityUsesVanillaEntityContract() {
        assertTrue(SpellDamageImmunities.isImmune(SpellDamageType.FIRE, new FireImmuneZombie()));
    }

    private static final class FireImmuneZombie extends EntityZombie {

        private FireImmuneZombie() {
            super((World) null);
            isImmuneToFire = true;
        }
    }
}
