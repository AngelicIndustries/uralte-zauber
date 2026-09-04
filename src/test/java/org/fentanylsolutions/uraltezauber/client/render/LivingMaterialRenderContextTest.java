package org.fentanylsolutions.uraltezauber.client.render;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

import net.minecraft.util.ResourceLocation;

import org.junit.Test;

public class LivingMaterialRenderContextTest {

    @Test
    public void substitutionsAreScopedAndNestSafely() {
        ResourceLocation original = new ResourceLocation("minecraft", "textures/entity/zombie/zombie.png");
        ResourceLocation stone = new ResourceLocation("minecraft", "textures/blocks/stone.png");
        ResourceLocation frost = new ResourceLocation("uraltezauber", "textures/entity/frost_overlay.png");

        assertSame(original, LivingMaterialRenderContext.substitute(original));
        LivingMaterialRenderContext.push(stone);
        try {
            assertEquals(stone, LivingMaterialRenderContext.substitute(original));
            LivingMaterialRenderContext.push(frost);
            try {
                assertEquals(frost, LivingMaterialRenderContext.substitute(original));
            } finally {
                LivingMaterialRenderContext.pop();
            }
            assertEquals(stone, LivingMaterialRenderContext.substitute(original));
        } finally {
            LivingMaterialRenderContext.pop();
        }
        assertSame(original, LivingMaterialRenderContext.substitute(original));
    }
}
