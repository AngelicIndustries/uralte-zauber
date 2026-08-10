package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.profiler.Profiler;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.entity.EntityZombieMinion;
import org.junit.Test;

public class InvigoratingPresenceBehaviorTest {

    @Test
    public void entityCastTargetsCasterAndOwnedMinionsButNotStrangers() {
        EntityZombie caster = new EntityZombie((World) null);
        EntityZombie stranger = new EntityZombie((World) null);
        EntityZombieMinion minion = new EntityZombieMinion(null, OwnerIdentity.of(caster), 600, 1, 1);

        assertTrue(InvigoratingPresenceBehavior.canAffect(caster, caster));
        assertTrue(InvigoratingPresenceBehavior.canAffect(caster, minion));
        assertFalse(InvigoratingPresenceBehavior.canAffect(caster, stranger));
    }

    @Test
    public void casterlessCastTargetsEveryLivingEntityAsDocumented() {
        assertTrue(InvigoratingPresenceBehavior.canAffect(null, new EntityZombie((World) null)));
    }

    @Test
    public void appliesOfficialStrengthTwoForFortyFiveSeconds() {
        EntityZombie target = new EntityZombie(new TestWorld());

        InvigoratingPresenceBehavior.applyStrength(target, 900, 1);

        PotionEffect effect = target.getActivePotionEffect(Potion.damageBoost);
        assertEquals(900, effect.getDuration());
        assertEquals(1, effect.getAmplifier());
    }

    private static final class TestWorld extends World {

        private TestWorld() {
            super(
                null,
                "invigorating-presence-behavior-test",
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
