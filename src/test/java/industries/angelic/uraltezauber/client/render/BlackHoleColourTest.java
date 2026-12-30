package industries.angelic.uraltezauber.client.render;

import static org.junit.Assert.assertArrayEquals;

import org.junit.Test;

import industries.angelic.uraltezauber.common.magic.MagicElement;

public class BlackHoleColourTest {

    @Test
    public void hexOverrideCanReturnToTheElementPalette() {
        float[] raum = SpellColours.element(MagicElement.RAUM);
        assertArrayEquals(raum, RenderBlackHole.colour("raum"), 0);
        assertArrayEquals(new float[] { 1, 0, .8F }, RenderBlackHole.colour("#FF00cc"), 0);
        assertArrayEquals(raum, RenderBlackHole.colour("bad value"), 0);
        assertArrayEquals(raum, RenderBlackHole.colour("raum"), 0);
    }
}
