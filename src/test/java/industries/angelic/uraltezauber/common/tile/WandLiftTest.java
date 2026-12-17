package industries.angelic.uraltezauber.common.tile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class WandLiftTest {

    @Test
    public void releaseAndRestartFromTheCurrentHeight() {
        WandLift lift = new WandLift();
        for (int i = 0; i < 8; i++) lift.tick(true, .3F);
        assertEquals(.5F, lift.height(1), .0001F);
        lift.tick(false, 0);
        assertEquals(.5F, lift.height(0), .0001F);
        assertTrue(lift.height(1) > .49F);
        for (int i = 1; i < 10; i++) lift.tick(false, 0);
        assertEquals(.25F, lift.height(1), .0001F);
        lift.tick(true, .05F);
        assertEquals(.25F, lift.height(0), .0001F);
        for (int i = 1; i < WandLift.RISE; i++) lift.tick(true, .95F);
        assertEquals(1, lift.height(1), .0001F);
        float gathered = lift.gather(1);
        assertTrue(gathered > .9F);
        for (int i = 0; i < WandLift.FALL; i++) {
            lift.tick(false, 0);
            assertTrue(lift.height(0) >= lift.height(1));
            assertEquals(gathered * lift.height(1), lift.gather(1), .0001F);
        }
        assertEquals(0, lift.height(1), .0001F);
        assertEquals(0, lift.gather(1), .0001F);
    }
}
