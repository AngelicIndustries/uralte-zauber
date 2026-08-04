package org.fentanylsolutions.uraltezauber.common.minion;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.minion.ISummonedCreature;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.junit.Test;

public class SummonedCreatureEventHandlerTest {

    @Test
    public void dismissesEveryOwnedSummonAndLeavesOtherOwnersAlone() {
        UUID owner = UUID.randomUUID();
        TestSummon first = new TestSummon(owner);
        TestSummon second = new TestSummon(owner);
        TestSummon other = new TestSummon(UUID.randomUUID());

        int dismissed = SummonedCreatureEventHandler
            .dismissOwnedSummons(Arrays.asList(first, "not an entity", other, second), owner);

        assertEquals(2, dismissed);
        assertTrue(first.dismissed);
        assertTrue(second.dismissed);
        assertFalse(other.dismissed);
    }

    private static final class TestSummon implements ISummonedCreature {

        private final UUID ownerId;
        private boolean dismissed;

        private TestSummon(UUID ownerId) {
            this.ownerId = ownerId;
        }

        @Override
        public ResourceLocation getSummoningSpellId() {
            return SpellIds.SUMMON_ZOMBIE;
        }

        @Override
        public void dismiss() {
            dismissed = true;
        }

        @Override
        public EntityLivingBase getSummoner() {
            return null;
        }

        @Override
        public int getRemainingLifetimeTicks() {
            return 0;
        }

        @Override
        public boolean isValidMinionTarget(EntityLivingBase target) {
            return false;
        }

        @Override
        public UUID getSpellOwnerId() {
            return ownerId;
        }

        @Override
        public Entity getSpellOwnerEntity() {
            return null;
        }
    }
}
