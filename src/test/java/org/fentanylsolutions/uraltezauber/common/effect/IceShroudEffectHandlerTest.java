package org.fentanylsolutions.uraltezauber.common.effect;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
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

public class IceShroudEffectHandlerTest {

    @Test
    public void directNearbyLivingAttackerReceivesConfiguredFrost() {
        int frostId = firstAvailablePotionId();
        PotionFrost previous = ModPotions.frost;
        try {
            ModPotions.frost = new PotionFrost(frostId, 0.5);
            TestWorld world = new TestWorld();
            EntityZombie defender = new EntityZombie(world);
            EntityZombie attacker = new EntityZombie(world);
            defender.setPosition(0, 64, 0);
            attacker.setPosition(2, 64, 0);

            assertTrue(IceShroudEffectHandler.retaliate(defender, DamageSource.causeMobDamage(attacker), 100, 1));
            PotionEffect frost = attacker.getActivePotionEffect(ModPotions.frost);
            assertNotNull(frost);
            assertEquals(100, frost.getDuration());
            assertEquals(1, frost.getAmplifier());
        } finally {
            ModPotions.frost = previous;
            Potion.potionTypes[frostId] = null;
        }
    }

    @Test
    public void projectilesRetaliatoryDamageAndDistantAttackersAreIgnored() {
        TestWorld world = new TestWorld();
        EntityZombie defender = new EntityZombie(world);
        EntityZombie attacker = new EntityZombie(world);
        defender.setPosition(0, 64, 0);
        attacker.setPosition(2, 64, 0);

        DamageSource projectile = DamageSource.causeMobDamage(attacker)
            .setProjectile();
        assertFalse(IceShroudEffectHandler.retaliate(defender, projectile, 100, 0));
        DamageSource retaliation = SpellDamage.directSource(SpellIds.ICE_SHROUD, attacker, SpellDamageType.FROST, true);
        assertFalse(IceShroudEffectHandler.retaliate(defender, retaliation, 100, 0));
        attacker.setPosition(10, 64, 0);
        assertFalse(IceShroudEffectHandler.retaliate(defender, DamageSource.causeMobDamage(attacker), 100, 0));
    }

    @Test
    public void invalidRetaliationPropertiesAreRejected() {
        TestWorld world = new TestWorld();
        EntityZombie defender = new EntityZombie(world);
        EntityZombie attacker = new EntityZombie(world);

        assertFalse(IceShroudEffectHandler.retaliate(defender, DamageSource.causeMobDamage(attacker), 0, 0));
        assertFalse(IceShroudEffectHandler.retaliate(defender, DamageSource.causeMobDamage(attacker), 100, -1));
    }

    private static int firstAvailablePotionId() {
        for (int id = 24; id < Potion.potionTypes.length; id++) {
            if (Potion.potionTypes[id] == null) {
                return id;
            }
        }
        throw new AssertionError("No available potion ID");
    }

    private static final class TestWorld extends World {

        private TestWorld() {
            super(
                null,
                "ice-shroud-effect-handler-test",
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
