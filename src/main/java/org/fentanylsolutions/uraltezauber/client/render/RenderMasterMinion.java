package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

public final class RenderMasterMinion extends RenderLiving {

    private final ResourceLocation texture;

    public RenderMasterMinion(ModelBase model, String texture, float shadow) {
        this(model, new ResourceLocation("uraltezauber", "textures/entity/" + texture + ".png"), shadow);
    }

    public RenderMasterMinion(ModelBase model, ResourceLocation texture, float shadow) {
        super(model, shadow);
        this.texture = texture;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return texture;
    }
}
