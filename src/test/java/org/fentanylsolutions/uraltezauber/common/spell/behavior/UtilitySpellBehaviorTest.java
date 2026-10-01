package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.*;

import net.minecraft.entity.passive.EntityPig;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataLoader;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

public class UtilitySpellBehaviorTest {

    @Test
    public void minePotencyMatchesHarvestTiersAndBlastIsBounded() {
        double increment = GameplayConfig.elementalWandPotencyIncreasePerTier;
        assertEquals(0, MineBehavior.harvestLevel(1));
        assertEquals(0, MineBehavior.harvestLevel(1 + increment));
        assertEquals(1, MineBehavior.harvestLevel(1 + increment * 2));
        assertEquals(2, MineBehavior.harvestLevel(1 + increment * 3));
        assertEquals(3, MineBehavior.harvestLevel(1 + increment * 4));
        assertEquals(0.5, MineBehavior.miningRadius(1), 0);
        assertEquals(1.23, MineBehavior.miningRadius(1 + GameplayConfig.blastIncreasePerLevel), 0.000001);
        assertEquals(8, MineBehavior.miningRadius(1000), 0);
    }

    @Test
    public void reversalWorksWithANonElementalWandAndHonoursDisabledCount() {
        assertEquals(1, UtilityRayBehavior.transferCount(1, 1));
        assertEquals(0, UtilityRayBehavior.transferCount(0, 10));
        assertEquals(
            4,
            UtilityRayBehavior.transferCount(1, 1 + 4 * GameplayConfig.elementalWandPotencyIncreasePerTier));
    }

    @Test
    public void reversalPreservesDurationAndOnlyRemovesHarmfulApplicableEffects() {
        var world = new SpellTestWorld();
        var caster = new EntityPig(world);
        var target = new EntityPig(world);
        caster.addPotionEffect(new PotionEffect(Potion.poison.id, 123, 1));
        caster.addPotionEffect(new PotionEffect(Potion.moveSpeed.id, 400, 2));
        var data = new SpellDataLoader(getClass().getClassLoader(), BuiltInSpellProperties.createRegistry())
            .load(new java.io.File("build/no-utility-overrides"));
        var context = new SpellCastContext(
            caster,
            ResolvedSpellProfile.resolve(data.require(SpellIds.REVERSAL), SpellModifiers.empty()),
            SpellCastSource.NPC);
        assertTrue(UtilityRayBehavior.transferEffects(context, target));
        assertFalse(caster.isPotionActive(Potion.poison));
        assertTrue(caster.isPotionActive(Potion.moveSpeed));
        assertEquals(
            123,
            target.getActivePotionEffect(Potion.poison)
                .getDuration());
        assertEquals(
            1,
            target.getActivePotionEffect(Potion.poison)
                .getAmplifier());
    }

    @Test
    public void evadeSidewaysIsHorizontalAndRespectsYaw() {
        var left = EvadeBehavior.sideways(0, 1, 1);
        var right = EvadeBehavior.sideways(90, -1, 2);
        assertEquals(1, left.xCoord, 0.000001);
        assertEquals(0, left.zCoord, 0.000001);
        assertEquals(0, right.xCoord, 0.000001);
        assertEquals(-2, right.zCoord, 0.000001);
        assertEquals(0, left.yCoord + right.yCoord, 0);
    }

    @Test
    public void divinationThresholdsAndRelativeDirectionsAreStable() {
        assertEquals(0, DivinationBehavior.strength(0));
        assertEquals(1, DivinationBehavior.strength(0.25));
        assertEquals(2, DivinationBehavior.strength(0.5));
        assertEquals(3, DivinationBehavior.strength(0.75));
        assertEquals(4, DivinationBehavior.strength(0.76));
        assertEquals(ForgeDirection.DOWN, DivinationBehavior.dominant(1, -4, 2));
        assertEquals("ahead", DivinationBehavior.relative(ForgeDirection.SOUTH, 0));
        assertEquals("left", DivinationBehavior.relative(ForgeDirection.EAST, 0));
        assertEquals("left", DivinationBehavior.relative(ForgeDirection.SOUTH, 90));
    }
}
