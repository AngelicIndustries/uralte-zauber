package org.fentanylsolutions.uraltezauber.common.magic;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class MagicGrowthTest {

    private static final double EPSILON = 1.0E-9;

    @Test
    public void aFullDaysTrainingGrowsAShareOfTheWayToTheCeiling() {
        assertEquals(30 + 10 * 0.15, MagicGrowth.grow(30, 40, 1, 0.15), EPSILON);
        assertEquals(30 + 10 * 0.15, MagicGrowth.grow(30, 40, 10, 0.15), EPSILON);
        assertEquals(30 + 10 * 0.15 / 2, MagicGrowth.grow(30, 40, 0.5, 0.15), EPSILON);
    }

    @Test
    public void nothingGrowsWithoutTrainingOrPastTheCeiling() {
        assertEquals(30, MagicGrowth.grow(30, 40, 0, 0.15), EPSILON);
        assertEquals(40, MagicGrowth.grow(40, 40, 1, 0.15), EPSILON);
        assertEquals(80, MagicGrowth.grow(80, 40, 1, 0.15), EPSILON);
    }

    @Test
    public void eachNightGrowsLessNearTheCeiling() {
        double first = MagicGrowth.grow(12, 40, 1, 0.15), second = MagicGrowth.grow(first, 40, 1, 0.15);
        assertEquals(4.2, first - 12, EPSILON);
        assertEquals((40 - first) * 0.15, second - first, EPSILON);
    }

    @Test
    public void onlyAHardPushTrainsTheChannel() {
        assertEquals(0, MagicGrowth.outfluxTraining(0.5), EPSILON);
        assertEquals(0.25, MagicGrowth.outfluxTraining(1), EPSILON);
        assertEquals(1, MagicGrowth.outfluxTraining(1.75), EPSILON);
    }

    @Test
    public void projectiveAndReceptiveFociShiftTheCeilings() {
        assertEquals(40, MagicGrowth.outfluxCeiling(1, 0, 0), EPSILON);
        assertEquals(0.4, MagicGrowth.influxCeiling(1, 0, 0), EPSILON);
        assertEquals(40 * 1.15, MagicGrowth.outfluxCeiling(1, 1, 0), EPSILON);
        assertEquals(0.4 / 1.5, MagicGrowth.influxCeiling(1, 1, 0), EPSILON);
        assertEquals(40 / 1.15, MagicGrowth.outfluxCeiling(1, 0, 1), EPSILON);
        assertEquals(0.4 * 1.5, MagicGrowth.influxCeiling(1, 0, 1), EPSILON);
        assertEquals(40, MagicGrowth.outfluxCeiling(1, 1, 1), EPSILON);
    }

    @Test
    public void stageCeilingsFollowTheWands() {
        assertEquals(12, MagicGrowth.outfluxCeiling(0, 0, 0), EPSILON);
        assertEquals(40, MagicGrowth.outfluxCeiling(1, 0, 0), EPSILON);
        assertEquals(120, MagicGrowth.outfluxCeiling(2, 0, 0), EPSILON);
        assertEquals(300, MagicGrowth.outfluxCeiling(3, 0, 0), EPSILON);
        assertEquals(300, MagicGrowth.outfluxCeiling(9, 0, 0), EPSILON);
        assertEquals(500, MagicGrowth.reserveCeiling(1, 0), EPSILON);
        assertEquals(750, MagicGrowth.reserveCeiling(1, 1), EPSILON);
    }

    @Test
    public void foci_leanTheGlobe() {
        int[] eldorn = new int[MagicElement.values().length];
        eldorn[MagicElement.ELDORN.ordinal()] = 1;
        // An apprentice who focused on Eldorn: up towards it, the base beside it, down across from it
        assertEquals(1.25, MagicGrowth.affinityCeiling(1, MagicElement.ELDORN, eldorn), EPSILON);
        assertEquals(1.1, MagicGrowth.affinityCeiling(1, MagicElement.WALD, eldorn), EPSILON);
        assertEquals(1.1, MagicGrowth.affinityCeiling(1, MagicElement.RAUM, eldorn), EPSILON);
        assertEquals(0.95, MagicGrowth.affinityCeiling(1, MagicElement.QUELL, eldorn), EPSILON);
        assertEquals(1.1, MagicGrowth.affinityCeiling(1, MagicElement.LYS, eldorn), EPSILON);
        // Two foci, Eldorn and Wald: the centre sits between them, rising for both by half the spread's reach
        int[] both = eldorn.clone();
        both[MagicElement.WALD.ordinal()] = 1;
        assertEquals(1.1 + 0.15 / 2, MagicGrowth.affinityCeiling(1, MagicElement.ELDORN, both), EPSILON);
        assertEquals(1.1 - 0.15 / 2, MagicGrowth.affinityCeiling(1, MagicElement.QUELL, both), EPSILON);
        // A master is strong everywhere
        assertEquals(2.0, MagicGrowth.affinityCeiling(3, MagicElement.ELDORN, eldorn), EPSILON);
        assertEquals(1.8, MagicGrowth.affinityCeiling(3, MagicElement.QUELL, eldorn), EPSILON);
        // Without foci, every element sits at the base
        assertEquals(
            1.3,
            MagicGrowth.affinityCeiling(2, MagicElement.RAUM, new int[MagicElement.values().length]),
            EPSILON);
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
