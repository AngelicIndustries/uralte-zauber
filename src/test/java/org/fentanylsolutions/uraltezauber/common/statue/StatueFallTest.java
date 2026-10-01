package org.fentanylsolutions.uraltezauber.common.statue;

import static org.junit.Assert.*;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

import org.junit.Test;

public class StatueFallTest {

    @Test
    public void gravityUsesNormalAccelerationAndFallDamageUsesVanillaThresholdAndJumpReduction() {
        assertEquals(-.0784, StatueBuoyancy.gravityVelocity(0), 1e-12);
        assertEquals((-.0784 - .08) * .98, StatueBuoyancy.gravityVelocity(-.0784), 1e-12);
        double velocity = 0;
        for (int tick = 0; tick < 1000; tick++) velocity = StatueBuoyancy.gravityVelocity(velocity);
        assertEquals(-3.92, velocity, 1e-6);
        assertEquals(0, StatueFall.damage(3, 0));
        assertEquals(1, StatueFall.damage(4, 0));
        assertEquals(7, StatueFall.damage(10, 0));
        assertEquals(5, StatueFall.damage(10, 2));
        assertEquals(0, StatueFall.damage(0, 0));
    }

    @Test
    public void shortFallsKeepBothStatuesIntactAndDamagingFallsUnmakeBeforeCallingNormalDamage() {
        for (StatueMaterial material : new StatueMaterial[] { StatueMaterial.ICE, StatueMaterial.STONE }) {
            RecordingZombie mob = new RecordingZombie();
            FrozenEntityState.applyClient(mob, new FrozenEntityState.Snapshot(material, 1000, 3, 0, StatuePose.ORIGIN));
            StatueFall.applyLandingDamage(mob, 3);
            assertTrue(FrozenEntityState.isFrozen(mob));
            assertEquals(0, mob.damageCalls);
            StatueFall.applyLandingDamage(mob, 10);
            assertFalse(FrozenEntityState.isFrozen(mob));
            assertEquals(1, mob.damageCalls);
            assertEquals(7, mob.damage, 0);
            assertSame(DamageSource.fall, mob.source);
            assertFalse(mob.frozenDuringDamage);
            assertFalse(mob.isDead); // The statue system must never manually kill/remove the original mob.
        }
    }

    private static final class RecordingZombie extends EntityZombie {

        int damageCalls;
        float damage;
        DamageSource source;
        boolean frozenDuringDamage;

        RecordingZombie() {
            super((World) null);
        }

        @Override
        public boolean attackEntityFrom(DamageSource source, float damage) {
            this.source = source;
            this.damage = damage;
            damageCalls++;
            frozenDuringDamage = FrozenEntityState.isFrozen(this);
            return false; // Forge/other mods can reject damage; the shell must still have released cleanly.
        }

        @Override
        public void playSound(String sound, float volume, float pitch) {}
    }
}
