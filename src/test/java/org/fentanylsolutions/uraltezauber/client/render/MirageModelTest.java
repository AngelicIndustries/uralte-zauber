package org.fentanylsolutions.uraltezauber.client.render;

import static org.junit.Assert.*;

import net.minecraft.client.model.*;

import org.junit.Test;

public class MirageModelTest {

    @Test
    public void bipedCreeperAndHorseGeometryKeepsUvsAndBoundedWaveMesh() throws Exception {
        var quads = ModelBox.class.getDeclaredField("quadList");
        quads.setAccessible(true);
        for (ModelBase model : new ModelBase[] { new ModelBiped(), new ModelCreeper(), new ModelHorse() }) {
            int boxes = 0;
            for (Object value : model.boxList) {
                for (Object box : ((ModelRenderer) value).cubeList) {
                    float[] mesh = MirageModel.mesh((TexturedQuad[]) quads.get(box));
                    assertTrue(mesh.length > 0);
                    assertEquals(0, mesh.length % 32);
                    assertTrue(mesh.length <= 6 * 8 * 4 * 8);
                    for (float coordinate : mesh) assertTrue(Float.isFinite(coordinate));
                    boxes++;
                }
            }
            assertTrue(boxes > 0);
        }
        for (int tick = 0; tick < 120; tick++) for (int y = -16; y < 32; y++) {
            double shift = MirageModel.displacement(y / 16.0, tick + .5, 7);
            assertTrue(Math.abs(shift) <= .090001);
            assertEquals(shift, MirageModel.displacement(y / 16.0, tick + .5, 7), 0);
        }
    }
}
