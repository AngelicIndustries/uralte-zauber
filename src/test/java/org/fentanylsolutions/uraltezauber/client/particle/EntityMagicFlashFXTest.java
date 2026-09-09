package org.fentanylsolutions.uraltezauber.client.particle;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.util.MathHelper;

import org.junit.Test;

public class EntityMagicFlashFXTest {

    @Test
    public void missileFlashOptsIntoUnlitRenderingWithoutChangingParticleLayerOrWritingDepth() {
        EntityMagicFlashFX flash = EntityMagicFlashFX.unlit(null, 1, 2, 3, 1, 1, 0.65F, 0.85F, 0.5F, 0.8F);
        assertTrue(flash.usesUnlitRendering());
        assertEquals(0, flash.getFXLayer());
        assertFalse(flash.writesDepth());
        assertEquals(1, flash.posX, 0);
        assertEquals(2, flash.posY, 0);
        assertEquals(3, flash.posZ, 0);
    }

    @Test
    public void sharedSmokeIceAndBombFlashesKeepTheirExistingRenderModes() {
        EntityMagicFlashFX smoke = new EntityMagicFlashFX(null, 0, 0, 0, 0, 0, 0, 0, 0, 0);
        EntityMagicFlashFX ice = new EntityMagicFlashFX(null, 0, 0, 0, 0.75F, 1, 1, 0.75F, 1, 1);
        EntityMagicFlashFX fire = new EntityMagicFlashFX(null, 0, 0, 0, 1, 0.6F, 0, 1, 0.15F, 0, 3, true);
        EntityMagicFlashFX poison = new EntityMagicFlashFX(null, 0, 0, 0, 0.4F, 0.6F, 0, 0.4F, 0.6F, 0, 5, true);
        assertFalse(smoke.usesUnlitRendering());
        assertFalse(ice.usesUnlitRendering());
        assertFalse(fire.usesUnlitRendering());
        assertFalse(poison.usesUnlitRendering());
        assertEquals(0, smoke.getFXLayer());
        assertEquals(0, ice.getFXLayer());
        assertEquals(3, fire.getFXLayer());
        assertEquals(3, poison.getFXLayer());
    }

    @Test
    public void sixTickExpansionOpacityAndColourFadeMatchTheOriginalFlash() {
        EntityMagicFlashFX flash = EntityMagicFlashFX.unlit(null, 0, 0, 0, 1, 1, 0.65F, 0.85F, 0.5F, 0.8F);
        for (int age = 0; age <= 6; age++) {
            assertFalse(flash.isDead);
            for (float partialTicks : new float[] { 0, 0.25F, 0.5F, 1 }) {
                float phase = (age + partialTicks - 1) / 6;
                assertEquals(0.6F * MathHelper.sin(phase * (float) Math.PI), flash.renderScale(partialTicks), 0);
                assertEquals(0.6F - phase * 0.5F, flash.renderAlpha(partialTicks), 0);
            }
            float blend = age / 6F;
            assertEquals(1 + (0.85F - 1) * blend, flash.getRedColorF(), 1.0E-6F);
            assertEquals(1 + (0.5F - 1) * blend, flash.getGreenColorF(), 1.0E-6F);
            assertEquals(0.65F + (0.8F - 0.65F) * blend, flash.getBlueColorF(), 1.0E-6F);
            flash.onUpdate();
        }
        assertTrue(flash.isDead);
    }
}
