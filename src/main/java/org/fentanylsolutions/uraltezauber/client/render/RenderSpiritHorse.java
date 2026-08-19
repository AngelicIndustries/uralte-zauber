package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.model.ModelHorse;
import net.minecraft.client.renderer.entity.RenderHorse;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySpiritHorse;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Vanilla horse renderer with the official spectral texture and synchronized dismissal fade. */
@SideOnly(Side.CLIENT)
public final class RenderSpiritHorse extends RenderHorse {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        UralteZauber.MODID,
        "textures/entity/spirit_horse.png");

    private float currentPartialTicks;

    public RenderSpiritHorse() {
        super(new ModelHorse(), 0.75F);
    }

    @Override
    public void doRender(EntityLivingBase entity, double x, double y, double z, float yaw, float partialTicks) {
        currentPartialTicks = partialTicks;
        GL11.glPushAttrib(
            GL11.GL_COLOR_BUFFER_BIT | GL11.GL_ENABLE_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        try {
            super.doRender(entity, x, y, z, yaw, partialTicks);
        } finally {
            GL11.glPopAttrib();
            currentPartialTicks = 0;
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityHorse horse) {
        return TEXTURE;
    }

    @Override
    protected void renderModel(EntityHorse horse, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch, float scale) {
        if (!(horse instanceof EntitySpiritHorse spiritHorse) || horse.isInvisible()) {
            super.renderModel(horse, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
            return;
        }

        bindEntityTexture(horse);
        GL11.glPushAttrib(
            GL11.GL_COLOR_BUFFER_BIT | GL11.GL_ENABLE_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        try {
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glAlphaFunc(GL11.GL_GREATER, 1 / 255F);
            GL11.glColor4f(1, 1, 1, spiritHorse.getOpacity(currentPartialTicks));
            GL11.glDepthMask(true);
            mainModel.render(horse, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        } finally {
            GL11.glPopAttrib();
        }
    }
}
