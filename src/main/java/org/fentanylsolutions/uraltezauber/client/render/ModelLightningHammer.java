package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.util.ResourceLocation;

/** Shared, cached geometry for the placed/thrown hammer and its held/inventory form. */
final class ModelLightningHammer extends ModelBase {

    static final ModelLightningHammer INSTANCE = new ModelLightningHammer();
    static final ResourceLocation TEXTURE = new ResourceLocation("uraltezauber:textures/entity/lightning_hammer.png");
    private final ModelRenderer[] pieces;

    private ModelLightningHammer() {
        textureWidth = textureHeight = 64;
        pieces = new ModelRenderer[] { box(0, 0, -10, 12, -6, 20, 12, 12), box(0, 24, -2, -2, -2, 4, 14, 4),
            box(0, 49, -2.5F, -7, -2.5F, 5, 5, 5), box(0, 42, -2.5F, 10, -2.5F, 5, 2, 5),
            box(20, 24, -8, 11, -7, 2, 14, 14), box(20, 24, 6, 11, -7, 2, 14, 14) };
    }

    private ModelRenderer box(int u, int v, float x, float y, float z, int w, int h, int d) {
        ModelRenderer part = new ModelRenderer(this, u, v);
        part.setTextureSize(64, 64);
        part.addBox(x, y, z, w, h, d);
        return part;
    }

    void draw() {
        for (ModelRenderer part : pieces) part.render(1 / 16F);
    }
}
