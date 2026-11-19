package org.fentanylsolutions.uraltezauber.common.magic;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class MagicGrowthTest {

    private static final double EPSILON = 1.0E-9;

    @Test
    public void theCurveRunsFromNoviceTowardsMaster() {
        assertEquals(10, MagicGrowth.valueAt(10, 300, 0), EPSILON);
        // Halfway, counted in multiples, after 30 days; three quarters after 90
        assertEquals(10 * Math.sqrt(30), MagicGrowth.valueAt(10, 300, 30), EPSILON);
        assertEquals(10 * Math.pow(30, 0.75), MagicGrowth.valueAt(10, 300, 90), EPSILON);
        // About five days to the weakest Fireball's 16
        assertEquals(16.3, MagicGrowth.valueAt(10, 300, 5), 0.05);
        assertTrue(MagicGrowth.valueAt(10, 300, 100000) < 300);
    }

    @Test
    public void daysAreTheCurvesInverse() {
        assertEquals(0, MagicGrowth.daysAt(10, 300, 10), EPSILON);
        assertEquals(30, MagicGrowth.daysAt(10, 300, 10 * Math.sqrt(30)), 1.0E-6);
        assertEquals(Double.POSITIVE_INFINITY, MagicGrowth.daysAt(10, 300, 300), EPSILON);
        assertTrue(MagicGrowth.daysAt(10, 300, 5) < 0);
    }

    @Test
    public void aNightAddsTheDaysPractice() {
        double grown = MagicGrowth.grow(MagicGrowth.valueAt(10, 300, 30), 10, 300, 1);
        assertEquals(MagicGrowth.valueAt(10, 300, 31), grown, 1.0E-9);
        // More than a full day counts as one
        assertEquals(grown, MagicGrowth.grow(MagicGrowth.valueAt(10, 300, 30), 10, 300, 5), 1.0E-9);
        assertEquals(
            MagicGrowth.valueAt(10, 300, 30.5),
            MagicGrowth.grow(MagicGrowth.valueAt(10, 300, 30), 10, 300, 0.5),
            1.0E-9);
    }

    @Test
    public void eachDayGrowsLessThanTheLast() {
        double early = MagicGrowth.valueAt(10, 300, 6) - MagicGrowth.valueAt(10, 300, 5);
        double late = MagicGrowth.valueAt(10, 300, 91) - MagicGrowth.valueAt(10, 300, 90);
        double ratioEarly = MagicGrowth.valueAt(10, 300, 6) / MagicGrowth.valueAt(10, 300, 5);
        double ratioLate = MagicGrowth.valueAt(10, 300, 91) / MagicGrowth.valueAt(10, 300, 90);
        assertTrue(ratioLate < ratioEarly);
        assertTrue(early > 0 && late > 0);
    }

    @Test
    public void nothingGrowsWithoutPracticeOrAtMastery() {
        assertEquals(30, MagicGrowth.grow(30, 10, 300, 0), EPSILON);
        assertEquals(300, MagicGrowth.grow(300, 10, 300, 1), EPSILON);
        assertEquals(1000, MagicGrowth.grow(1000, 10, 300, 1), EPSILON);
    }

    @Test
    public void aValueBelowTheNovicesStillGrows() {
        double grown = MagicGrowth.grow(5, 10, 300, 1);
        assertTrue(grown > 5);
        assertTrue(grown < MagicGrowth.valueAt(10, 300, 1));
    }

    @Test
    public void onlyAHardPushTrainsTheChannel() {
        assertEquals(0, MagicGrowth.channelTraining(0.5), EPSILON);
        assertEquals(0, MagicGrowth.channelTraining(0.75), EPSILON);
        assertEquals(0.25, MagicGrowth.channelTraining(1), EPSILON);
    }

    @Test
    public void spellElementsMapOntoTheGlobe() {
        assertEquals(
            MagicElement.ELDORN,
            MagicElement.of(org.fentanylsolutions.uraltezauber.api.spell.SpellElement.FIRE));
        assertEquals(
            MagicElement.ELDORN,
            MagicElement.of(org.fentanylsolutions.uraltezauber.api.spell.SpellElement.LIGHTNING));
        assertEquals(
            MagicElement.QUELL,
            MagicElement.of(org.fentanylsolutions.uraltezauber.api.spell.SpellElement.ICE));
        assertEquals(
            MagicElement.LYS,
            MagicElement.of(org.fentanylsolutions.uraltezauber.api.spell.SpellElement.MAGIC));
        assertEquals(
            MagicElement.RAUM,
            MagicElement.of(org.fentanylsolutions.uraltezauber.api.spell.SpellElement.SORCERY));
        assertEquals(MagicElement.QUELL, MagicElement.fromName("Quell"));
        assertEquals(null, MagicElement.fromName("lightning"));
    }
}
