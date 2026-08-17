package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.profiler.Profiler;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.event.entity.EntityStruckByLightningEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;

import org.fentanylsolutions.uraltezauber.api.damage.ISpellDamageSource;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.junit.Test;

public class SpellLightningEventHandlerTest {

    @Test
    public void replacesOneVanillaFireHitWithAttributedShockDamageWithoutKnockback() {
        TestWorld world = new TestWorld();
        EntityZombie caster = new EntityZombie(world);
        EntitySpellLightningBolt lightning = EntitySpellLightningBolt
            .create(world, OwnerIdentity.of(caster), 4, 5, 6, 7);
        RecordingZombie target = new RecordingZombie(world);
        target.motionX = 1;
        target.motionY = 2;
        target.motionZ = 3;

        EntityStruckByLightningEvent struck = new EntityStruckByLightningEvent(target, lightning);
        SpellLightningEventHandler.INSTANCE.onEntityStruck(struck);

        assertFalse(struck.isCanceled());
        assertEquals(7, target.damage, 0);
        assertTrue(target.source instanceof ISpellDamageSource);
        ISpellDamageSource source = (ISpellDamageSource) target.source;
        assertEquals(SpellIds.LIGHTNING_BOLT, source.getSpellId());
        assertEquals(SpellDamageType.SHOCK, source.getSpellDamageType());
        assertEquals(1, target.motionX, 0);
        assertEquals(2, target.motionY, 0);
        assertEquals(3, target.motionZ, 0);
        assertTrue(
            target.getEntityData()
                .hasKey(SpellLightningEventHandler.SUPPRESS_VANILLA_DAMAGE_TAG));

        LivingAttackEvent vanillaDamage = new CancelableLivingAttackEvent(target, DamageSource.inFire, 5);
        SpellLightningEventHandler.INSTANCE.onLivingAttack(vanillaDamage);
        assertTrue(vanillaDamage.isCanceled());
        assertFalse(
            target.getEntityData()
                .hasKey(SpellLightningEventHandler.SUPPRESS_VANILLA_DAMAGE_TAG));

        LivingAttackEvent laterFireDamage = new CancelableLivingAttackEvent(target, DamageSource.inFire, 1);
        SpellLightningEventHandler.INSTANCE.onLivingAttack(laterFireDamage);
        assertFalse(laterFireDamage.isCanceled());
    }

    @Test
    public void ignoresOrdinaryLightningAndRestoresTheFireTickRuleAfterConstruction() {
        TestWorld world = new TestWorld();
        EntityZombie caster = new EntityZombie(world);
        RecordingZombie target = new RecordingZombie(world);
        assertTrue(
            world.getGameRules()
                .getGameRuleBooleanValue("doFireTick"));

        EntitySpellLightningBolt spellLightning = EntitySpellLightningBolt
            .create(world, OwnerIdentity.of(caster), 0, 0, 0, 5);

        assertTrue(
            world.getGameRules()
                .getGameRuleBooleanValue("doFireTick"));
        assertEquals(caster.getUniqueID(), spellLightning.getSpellOwnerId());
        assertSame(caster, spellLightning.getSpellOwnerEntity());

        EntityLightningBolt ordinaryLightning = new EntityLightningBolt(world, 0, 0, 0);
        SpellLightningEventHandler.INSTANCE.onEntityStruck(new EntityStruckByLightningEvent(target, ordinaryLightning));
        assertEquals(0, target.damage, 0);
    }

    private static final class RecordingZombie extends EntityZombie {

        private DamageSource source;
        private float damage;

        private RecordingZombie(World world) {
            super(world);
        }

        @Override
        public boolean attackEntityFrom(DamageSource source, float amount) {
            this.source = source;
            damage = amount;
            motionX = 10;
            motionY = 11;
            motionZ = 12;
            return true;
        }
    }

    /** Forge normally injects this override at runtime; plain unit tests do not run that transformer. */
    private static final class CancelableLivingAttackEvent extends LivingAttackEvent {

        private CancelableLivingAttackEvent(RecordingZombie target, DamageSource source, float damage) {
            super(target, source, damage);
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
                "spell-lightning-event-handler-test",
                WorldProvider.getProviderForDimension(0),
                new WorldSettings(0, WorldSettings.GameType.SURVIVAL, false, false, WorldType.DEFAULT),
                new Profiler());
        }

        @Override
        public boolean doChunksNearChunkExist(int x, int y, int z, int radius) {
            return false;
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
