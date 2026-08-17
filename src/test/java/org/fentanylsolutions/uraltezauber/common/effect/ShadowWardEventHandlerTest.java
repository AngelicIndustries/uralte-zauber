package org.fentanylsolutions.uraltezauber.common.effect;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.profiler.Profiler;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.event.entity.living.LivingAttackEvent;

import org.fentanylsolutions.uraltezauber.api.damage.ISpellDamageSource;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.junit.Test;

public class ShadowWardEventHandlerTest {

    @Test
    public void splitsBlockableDamageIntoRetainedAndRetaliatoryMagicDamage() {
        TestWorld world = new TestWorld();
        RecordingZombie defender = new RecordingZombie(world);
        RecordingZombie attacker = new RecordingZombie(world);
        CancelableLivingAttackEvent event = new CancelableLivingAttackEvent(
            defender,
            DamageSource.causeMobDamage(attacker),
            10);

        assertTrue(ShadowWardEventHandler.redirectAttack(event, 0.5));

        assertTrue(event.isCanceled());
        assertSame(DamageSource.magic, defender.receivedSource);
        assertEquals(5, defender.receivedAmount, 0);
        assertEquals(5, attacker.receivedAmount, 0);
        assertTrue(attacker.receivedSource instanceof ISpellDamageSource);
        ISpellDamageSource reflected = (ISpellDamageSource) attacker.receivedSource;
        assertEquals(SpellIds.SHADOW_WARD, reflected.getSpellId());
        assertEquals(SpellDamageType.MAGIC, reflected.getSpellDamageType());
        assertTrue(reflected.isRetaliatory());
        assertSame(defender, attacker.receivedSource.getEntity());
    }

    @Test
    public void projectileDamageFromALivingShooterIsReflected() {
        TestWorld world = new TestWorld();
        RecordingZombie defender = new RecordingZombie(world);
        RecordingZombie attacker = new RecordingZombie(world);
        DamageSource projectile = DamageSource.causeMobDamage(attacker)
            .setProjectile();
        CancelableLivingAttackEvent event = new CancelableLivingAttackEvent(defender, projectile, 8);

        assertTrue(ShadowWardEventHandler.redirectAttack(event, 0.25));
        assertEquals(6, defender.receivedAmount, 0);
        assertEquals(2, attacker.receivedAmount, 0);
    }

    @Test
    public void unblockableRetaliatoryAndCasterlessDamageAreIgnored() {
        TestWorld world = new TestWorld();
        RecordingZombie defender = new RecordingZombie(world);
        RecordingZombie attacker = new RecordingZombie(world);

        DamageSource unblockable = DamageSource.causeMobDamage(attacker)
            .setDamageBypassesArmor();
        CancelableLivingAttackEvent unblockableEvent = new CancelableLivingAttackEvent(defender, unblockable, 4);
        assertFalse(ShadowWardEventHandler.redirectAttack(unblockableEvent, 0.5));
        assertFalse(unblockableEvent.isCanceled());

        DamageSource retaliatory = SpellDamage
            .directSource(SpellIds.STATIC_AURA, attacker, SpellDamageType.SHOCK, true);
        CancelableLivingAttackEvent retaliatoryEvent = new CancelableLivingAttackEvent(defender, retaliatory, 4);
        assertFalse(ShadowWardEventHandler.redirectAttack(retaliatoryEvent, 0.5));
        assertFalse(retaliatoryEvent.isCanceled());

        CancelableLivingAttackEvent casterlessEvent = new CancelableLivingAttackEvent(defender, DamageSource.fall, 4);
        assertFalse(ShadowWardEventHandler.redirectAttack(casterlessEvent, 0.5));
        assertFalse(casterlessEvent.isCanceled());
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

    /** Forge normally injects this override at runtime; plain unit tests do not run that transformer. */
    private static final class CancelableLivingAttackEvent extends LivingAttackEvent {

        private CancelableLivingAttackEvent(EntityLivingBase target, DamageSource source, float amount) {
            super(target, source, amount);
        }

        @Override
        public boolean isCancelable() {
            return true;
        }
    }

    private static final class TestWorld extends World {

        private TestWorld() {
            super(
                null,
                "shadow-ward-event-handler-test",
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
