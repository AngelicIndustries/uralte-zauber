package org.fentanylsolutions.uraltezauber.common.minion;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.UUID;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.spell.SpellContainerItem;
import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.junit.Test;

public class SummonedCreatureInteractionTest {

    private static final int CAPACITY = 700;
    private static final int SLOTS = 2;

    @Test
    public void selectedWandSpellMustMatchTheOwnersMinion() {
        UUID owner = UUID.randomUUID();
        ItemStack wand = new ItemStack(new TestWand());
        WandData.setSpells(wand, CAPACITY, SLOTS, Arrays.asList(SpellIds.SUMMON_ZOMBIE, SpellIds.SUMMON_SKELETON));

        assertEquals(SpellIds.SUMMON_ZOMBIE, SummonedCreatureInteraction.getHeldSpellId(wand));
        assertTrue(SummonedCreatureInteraction.canDismiss(owner, owner, true, SpellIds.SUMMON_ZOMBIE, wand));
        assertFalse(SummonedCreatureInteraction.canDismiss(owner, owner, true, SpellIds.SUMMON_SKELETON, wand));

        WandData.selectSpell(wand, CAPACITY, SLOTS, 1);
        assertEquals(SpellIds.SUMMON_SKELETON, SummonedCreatureInteraction.getHeldSpellId(wand));
        assertTrue(SummonedCreatureInteraction.canDismiss(owner, owner, true, SpellIds.SUMMON_SKELETON, wand));
    }

    @Test
    public void dismissalRequiresSneakingAndExactOwnership() {
        UUID owner = UUID.randomUUID();
        ItemStack spell = new ItemStack(new TestSpellContainer(SpellIds.SUMMON_SNOW_GOLEM));

        assertEquals(SpellIds.SUMMON_SNOW_GOLEM, SummonedCreatureInteraction.getHeldSpellId(spell));
        assertFalse(SummonedCreatureInteraction.canDismiss(owner, owner, false, SpellIds.SUMMON_SNOW_GOLEM, spell));
        assertFalse(
            SummonedCreatureInteraction.canDismiss(owner, UUID.randomUUID(), true, SpellIds.SUMMON_SNOW_GOLEM, spell));
        assertTrue(SummonedCreatureInteraction.canDismiss(owner, owner, true, SpellIds.SUMMON_SNOW_GOLEM, spell));
        assertNull(SummonedCreatureInteraction.getHeldSpellId(new ItemStack(new Item())));
        assertNull(SummonedCreatureInteraction.getHeldSpellId(null));
    }

    private static final class TestWand extends Item implements WandItem {

        @Override
        public int getManaCapacity(ItemStack stack) {
            return CAPACITY;
        }

        @Override
        public int getSpellSlotCount(ItemStack stack) {
            return SLOTS;
        }

        @Override
        public SpellTier getTier(ItemStack stack) {
            return SpellTier.NOVICE;
        }
    }

    private static final class TestSpellContainer extends Item implements SpellContainerItem {

        private final ResourceLocation spell;

        private TestSpellContainer(ResourceLocation spell) {
            this.spell = spell;
        }

        @Override
        public ResourceLocation getSpellId(ItemStack stack) {
            return spell;
        }
    }
}
