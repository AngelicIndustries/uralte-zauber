package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.projectile.EntityLargeFireball;
import net.minecraft.entity.projectile.EntitySmallFireball;
import net.minecraft.world.World;

import org.junit.Test;

public class VanillaFireballReplacementTest {

    @Test
    public void summonedBlazeFireballsAreNotReplacedAgain() {
        assertTrue(VanillaFireballReplacement.shouldReplace(new EntitySmallFireball(null)));
        assertFalse(VanillaFireballReplacement.shouldReplace(new EntityBlazeMinionFireball(null)));
    }

    @Test
    public void smallReplacementCopiesShooterAndConvertsAccelerationToVelocity() {
        EntityZombie shooter = new EntityZombie((World) null);
        EntitySmallFireball vanilla = new EntitySmallFireball(null);
        vanilla.shootingEntity = shooter;
        vanilla.setPosition(1, 2, 3);
        vanilla.accelerationX = 0.1;
        vanilla.accelerationY = -0.05;
        vanilla.accelerationZ = 0.025;

        EntityMagicFireball replacement = VanillaFireballReplacement.fromVanilla(vanilla);

        assertEquals(shooter.getUniqueID(), replacement.getSpellOwnerId());
        assertEquals(1, replacement.posX, 0);
        assertEquals(2, replacement.posY, 0);
        assertEquals(3, replacement.posZ, 0);
        assertEquals(1, replacement.motionX, 0);
        assertEquals(-0.5, replacement.motionY, 0);
        assertEquals(0.25, replacement.motionZ, 0);
        assertEquals(5, replacement.getSpellDamage(), 0);
        assertEquals(5, replacement.getBurnDuration());
        assertEquals(40, replacement.getLifetime());
    }

    @Test
    public void largeReplacementRetainsExplosionPowerWithoutDirectBurning() {
        EntityLargeFireball vanilla = new EntityLargeFireball(null);
        vanilla.field_92057_e = 4;
        vanilla.accelerationZ = 0.1;

        EntityLargeMagicFireball replacement = VanillaFireballReplacement.fromVanilla(vanilla);

        assertEquals(6, replacement.getSpellDamage(), 0);
        assertEquals(0, replacement.getBurnDuration());
        assertEquals(4, replacement.getExplosionPower(), 0);
        assertEquals(75, replacement.getLifetime());
        assertEquals(1, replacement.motionZ, 0);
        assertNull(replacement.getSpellOwnerEntity());
    }
}
