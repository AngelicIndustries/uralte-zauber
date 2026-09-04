package org.fentanylsolutions.uraltezauber.client.render;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class FrostSkinTextureCacheTest {

    @Test
    public void blendsFrostIntoOpaqueSkinWhileKeepingItsAlpha() {
        int source = 0xFF204060;
        int frost = 0x8070D0FF;

        int fused = FrostSkinTextureCache.blend(source, frost, 0.5F);

        assertEquals(0xFF346488, fused);
    }

    @Test
    public void leavesTransparentSkinPixelsTransparent() {
        assertEquals(0x00123456, FrostSkinTextureCache.blend(0x00123456, 0xFFFFFFFF, 1));
    }

    @Test
    public void clampsStrengthBeforeBlending() {
        assertEquals(0xFFABCDEF, FrostSkinTextureCache.blend(0xFFABCDEF, 0xFFFFFFFF, -1));
        assertEquals(0xFFFFFFFF, FrostSkinTextureCache.blend(0xFF000000, 0xFFFFFFFF, 2));
    }
}
