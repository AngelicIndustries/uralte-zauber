package org.fentanylsolutions.uraltezauber.common.effect;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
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

import org.fentanylsolutions.uraltezauber.api.damage.ISpellDamageSource;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.junit.Test;

public class StaticAuraEffectHandlerTest {

    @Test
    public void directNearbyLivingAttackerReceivesConfiguredRetaliatoryShockDamage() {
        TestWorld world = new TestWorld();
        EntityZombie defender = new EntityZombie(world);
        RecordingZombie attacker = new RecordingZombie(world);
        defender.setPosition(0, 64, 0);
        attacker.setPosition(2, 64, 0);

        assertTrue(StaticAuraEffectHandler.retaliate(defender, DamageSource.causeMobDamage(attacker), 4));
        assertEquals(4, attacker.receivedAmount, 0);
        assertTrue(attacker.receivedSource instanceof ISpellDamageSource);
        ISpellDamageSource spellSource = (ISpellDamageSource) attacker.receivedSource;
        assertEquals(SpellIds.STATIC_AURA, spellSource.getSpellId());
        assertEquals(SpellDamageType.SHOCK, spellSource.getSpellDamageType());
        assertTrue(spellSource.isRetaliatory());
        assertSame(defender, attacker.receivedSource.getEntity());
    }

    @Test
    public void projectilesRetaliatoryDamageAndDistantAttackersAreIgnored() {
        TestWorld world = new TestWorld();
        EntityZombie defender = new EntityZombie(world);
        RecordingZombie attacker = new RecordingZombie(world);
        defender.setPosition(0, 64, 0);
        attacker.setPosition(2, 64, 0);

        DamageSource projectile = DamageSource.causeMobDamage(attacker)
            .setProjectile();
        assertFalse(StaticAuraEffectHandler.retaliate(defender, projectile, 4));
        DamageSource retaliation = SpellDamage
            .directSource(SpellIds.STATIC_AURA, attacker, SpellDamageType.SHOCK, true);
        assertFalse(StaticAuraEffectHandler.retaliate(defender, retaliation, 4));
        attacker.setPosition(10, 64, 0);
        assertFalse(StaticAuraEffectHandler.retaliate(defender, DamageSource.causeMobDamage(attacker), 4));
        assertNull(attacker.receivedSource);
    }

    @Test
    public void invalidDamageIsRejected() {
        TestWorld world = new TestWorld();
        EntityZombie defender = new EntityZombie(world);
        RecordingZombie attacker = new RecordingZombie(world);

        assertFalse(StaticAuraEffectHandler.retaliate(defender, DamageSource.causeMobDamage(attacker), 0));
        assertFalse(StaticAuraEffectHandler.retaliate(defender, DamageSource.causeMobDamage(attacker), Double.NaN));
        assertFalse(
            StaticAuraEffectHandler
                .retaliate(defender, DamageSource.causeMobDamage(attacker), Double.POSITIVE_INFINITY));
        assertFalse(
            StaticAuraEffectHandler.retaliate(defender, DamageSource.causeMobDamage(attacker), Double.MAX_VALUE));
    }

    private static final class RecordingZombie extends EntityZombie {

        private DamageSource receivedSource;
        private float receivedAmount;

        private RecordingZombie(World world) {
            super(world);
        }

        @Override
        public boolean attackEntityFrom(DamageSource source, float amount) {
            receivedSource = source;
            receivedAmount = amount;
            return true;
        }
    }

    private static final class TestWorld extends World {

        private TestWorld() {
            super(
                null,
                "static-aura-effect-handler-test",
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
