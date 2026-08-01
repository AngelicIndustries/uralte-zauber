package org.fentanylsolutions.uraltezauber.common.damage;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.boss.EntityWither;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntitySnowman;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;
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

    @Test
    public void includesOfficialVanillaWitherImmunities() {
        EntitySkeleton normalSkeleton = new EntitySkeleton((World) null);
        EntitySkeleton witherSkeleton = new EntitySkeleton((World) null);
        witherSkeleton.setSkeletonType(1);

        assertTrue(SpellDamageImmunities.isImmune(SpellDamageType.WITHER, new EntityWither((World) null)));
        assertTrue(SpellDamageImmunities.isImmune(SpellDamageType.WITHER, witherSkeleton));
        assertFalse(SpellDamageImmunities.isImmune(SpellDamageType.WITHER, normalSkeleton));
    }

    @Test
    public void configuredEntitiesCanReceiveAdditionalWitherImmunity() {
        String[] previous = GameplayConfig.witherImmuneEntities;
        try {
            EntityZombie zombie = new EntityZombie((World) null);
            GameplayConfig.witherImmuneEntities = new String[] { EntityZombie.class.getName() };

            assertTrue(SpellDamageImmunities.isImmune(SpellDamageType.WITHER, zombie));
        } finally {
            GameplayConfig.witherImmuneEntities = previous;
        }
    }

    private static final class FireImmuneZombie extends EntityZombie {

        private FireImmuneZombie() {
            super((World) null);
            isImmuneToFire = true;
        }
    }
}
