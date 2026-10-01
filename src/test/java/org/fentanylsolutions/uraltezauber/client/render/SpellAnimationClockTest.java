package org.fentanylsolutions.uraltezauber.client.render;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class SpellAnimationClockTest {

    @Test
    public void presentationClockAdvancesIndependentlyOfEntityAndWorldTicks() {
        var clock = new SpellAnimationClock();
        clock.frame(0, false);
        clock.frame(25_000_000L, false);
        assertEquals(.025F, clock.seconds(), .00001F);
        clock.frame(75_000_000L, false);
        assertEquals(.075F, clock.seconds(), .00001F);
        clock.frame(75_000_000L, false);
        assertEquals(.075F, clock.seconds(), .00001F);
        clock.frame(10_000_000_000L, true);
        clock.frame(20_000_000_000L, false);
        assertEquals(.075F, clock.seconds(), .00001F);
        clock.frame(20_025_000_000L, false);
        assertEquals(.1F, clock.seconds(), .00001F);
    }

    @Test
    public void renderStallsCannotCauseLargePatternJumps() {
        var clock = new SpellAnimationClock();
        clock.frame(0, false);
        clock.frame(5_000_000_000L, false);
        assertEquals(.1F, clock.seconds(), .00001F);
    }
}
