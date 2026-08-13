package org.fentanylsolutions.uraltezauber.common.effect;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.profiler.Profiler;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.junit.Test;

public class FireskinEffectHandlerTest {

    @Test
    public void directNearbyLivingAttackerBurnsForConfiguredSeconds() {
        TestWorld world = new TestWorld();
        RecordingZombie defender = new RecordingZombie(world);
        RecordingZombie attacker = new RecordingZombie(world);
        defender.setPosition(0, 64, 0);
        attacker.setPosition(2, 64, 0);

        assertTrue(FireskinEffectHandler.retaliate(defender, DamageSource.causeMobDamage(attacker), 5));
        assertTrue(attacker.fireSeconds == 5);
    }

    @Test
    public void projectilesRetaliatoryDamageAndDistantAttackersAreIgnored() {
        TestWorld world = new TestWorld();
        RecordingZombie defender = new RecordingZombie(world);
        RecordingZombie attacker = new RecordingZombie(world);
        defender.setPosition(0, 64, 0);
        attacker.setPosition(2, 64, 0);

        DamageSource projectile = DamageSource.causeMobDamage(attacker)
            .setProjectile();
        assertFalse(FireskinEffectHandler.retaliate(defender, projectile, 5));
        DamageSource retaliation = SpellDamage.directSource(SpellIds.FIRESKIN, attacker, SpellDamageType.FIRE, true);
        assertFalse(FireskinEffectHandler.retaliate(defender, retaliation, 5));
        attacker.setPosition(10, 64, 0);
        assertFalse(FireskinEffectHandler.retaliate(defender, DamageSource.causeMobDamage(attacker), 5));
        assertTrue(attacker.fireSeconds == 0);
    }

    @Test
    public void invalidBurnDurationIsRejected() {
        TestWorld world = new TestWorld();
        RecordingZombie defender = new RecordingZombie(world);
        RecordingZombie attacker = new RecordingZombie(world);

        assertFalse(FireskinEffectHandler.retaliate(defender, DamageSource.causeMobDamage(attacker), 0));
        assertFalse(
            FireskinEffectHandler
                .retaliate(defender, DamageSource.causeMobDamage(attacker), Integer.MAX_VALUE / 20 + 1));
    }

    private static final class RecordingZombie extends EntityZombie {

        private int fireSeconds;

        private RecordingZombie(World world) {
            super(world);
        }

        @Override
        public void setFire(int seconds) {
            fireSeconds = seconds;
        }
    }

    private static final class TestWorld extends World {

        private TestWorld() {
            super(
                null,
                "fireskin-effect-handler-test",
                WorldProvider.getProviderForDimension(0),
                new WorldSettings(0, WorldSettings.GameType.SURVIVAL, false, false, WorldType.DEFAULT),
                new Profiler());
        }

        @Override
        protected IChunkProvider createChunkProvider() {
            return null;
        }

        @Override
        protected int func_152379_p() {
            return 0;
        }

        @Override
        public Entity getEntityByID(int id) {
            return null;
        }
    }
}
