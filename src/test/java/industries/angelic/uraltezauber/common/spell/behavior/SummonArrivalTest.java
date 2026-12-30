package industries.angelic.uraltezauber.common.spell.behavior;

import static industries.angelic.uraltezauber.common.spell.behavior.SpellBehaviorEffects.arrivalRadius;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SummonArrivalTest {

    @Test
    public void soloArrivalGrowsThroughThePowerRangeButStaysWithinTheRenderLimit() {
        for (double width : new double[] { .6, 1, 1.4, 3 }) {
            double weak = arrivalRadius(width, 1, 1);
            double middle = arrivalRadius(width, 2, 1);
            double strong = arrivalRadius(width, 3.5, 1);
            assertTrue(weak < middle && middle < strong && strong >= weak * 2);
            assertEquals(strong, arrivalRadius(width, 10, 1), 0);
            assertTrue(strong <= 3);
        }
    }

    @Test
    public void largeGroupsKeepIndividualArrivalsSmall() {
        for (int count : new int[] { 2, 8, 40, 64 }) {
            assertTrue(arrivalRadius(.4, 2, count) < arrivalRadius(1.4, 2, count));
            assertTrue(arrivalRadius(1.4, 3.5, count) < .8);
        }
    }
}
