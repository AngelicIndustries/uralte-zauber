package org.fentanylsolutions.uraltezauber.client.render;

import static org.junit.Assert.*;

import org.junit.Test;

public class BubbleFormationTest {

    @Test
    public void expandsFromCentreAndSettlesWithoutOvershootOrPersistentFlash() {
        assertEquals(0, BubbleFormation.radius(BubbleFormation.progress(0)), 0);
        float previous = 0;
        for (int frame = 0; frame <= 240; frame++) {
            float progress = BubbleFormation.progress(frame / 10F);
            float radius = BubbleFormation.radius(progress);
            assertTrue(radius >= previous - 1.0E-6 && radius <= 1);
            assertTrue(BubbleFormation.glow(progress) >= 0 && BubbleFormation.glow(progress) <= 1);
            previous = radius;
        }
        assertEquals(.5F, BubbleFormation.radius(BubbleFormation.progress(10)), 0);
        assertEquals(1, BubbleFormation.radius(BubbleFormation.progress(20)), 0);
        assertEquals(0, BubbleFormation.glow(1), 0);
        assertTrue(BubbleFormation.radius(.001F) < .000001F);
        assertEquals(1, BubbleFormation.radius(.999F), .000001F);
        assertEquals(0, BubbleFormation.opacity(0, 300), 0);
        assertEquals(1, BubbleFormation.opacity(20, 280), 0);
        assertEquals(.5F, BubbleFormation.opacity(295, 5), 0);
    }
}
