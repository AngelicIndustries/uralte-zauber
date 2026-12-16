package industries.angelic.uraltezauber.client.render;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class SkinTextureCacheTest {

    @Test
    public void blendsFrostIntoOpaqueSkinWhileKeepingItsAlpha() {
        int source = 0xFF204060;
        int frost = 0x8070D0FF;

        int fused = SkinTextureCache.blend(source, frost, 0.5F);

        assertEquals(0xFF346488, fused);
    }

    @Test
    public void leavesTransparentSkinPixelsTransparent() {
        assertEquals(0x00123456, SkinTextureCache.blend(0x00123456, 0xFFFFFFFF, 1));
    }

    @Test
    public void clampsStrengthBeforeBlending() {
        assertEquals(0xFFABCDEF, SkinTextureCache.blend(0xFFABCDEF, 0xFFFFFFFF, -1));
        assertEquals(0xFFFFFFFF, SkinTextureCache.blend(0xFF000000, 0xFFFFFFFF, 2));
    }

    @Test
    public void materialTakesTheSkinsShapeAndItsOwnColour() {
        int white = SkinTextureCache.OPAQUE_WHITE;
        assertEquals(0xFF70D0FF, SkinTextureCache.replace(0xFF204060, 0xFF70D0FF, white));
        assertEquals(0, SkinTextureCache.replace(0x00204060, 0xFF70D0FF, white));
        assertEquals(0x8070D0FF, SkinTextureCache.replace(0x80204060, 0xFF70D0FF, white));
        assertEquals(0x4070D0FF, SkinTextureCache.replace(0x80204060, 0x8070D0FF, white));
    }

    @Test
    public void materialBakesInTheTintAndItsAlpha() {
        assertEquals(0xC0388060, SkinTextureCache.replace(0xFF000000, 0xFF70FFC0, 0xC080807F));
        assertEquals(0x60388060, SkinTextureCache.replace(0x80000000, 0xFF70FFC0, 0xC080807F));
    }

    @Test
    public void materialRepeatsEverySixteenModelTexels() {
        assertEquals(16, SkinTextureCache.tilePixels(128, 128));
        assertEquals(32, SkinTextureCache.tilePixels(128, 64));
        assertEquals(16, SkinTextureCache.tilePixels(1024, 0));
    }

    @Test
    public void patternSamplingStretchesOneRepeatOverTheTile() {
        int[] pixels = new int[16 * 16];
        for (int index = 0; index < pixels.length; index++) pixels[index] = index;
        SkinTextureCache.Pattern pattern = new SkinTextureCache.Pattern(pixels, 16, 16);

        assertEquals(0, pattern.sample(0, 0, 32));
        assertEquals(0, pattern.sample(1, 1, 32));
        assertEquals(16 + 1, pattern.sample(2, 2, 32));
        assertEquals(0, pattern.sample(32, 64, 32));
        assertEquals(15 * 16 + 15, pattern.sample(15, 15, 16));
    }
}
