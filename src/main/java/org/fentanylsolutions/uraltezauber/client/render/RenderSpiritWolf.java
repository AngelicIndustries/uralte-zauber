package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.model.ModelWolf;
import net.minecraft.client.renderer.entity.RenderWolf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySpiritWolf;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Vanilla wolf renderer with a synchronized, shader-safe dismissal fade. */
@SideOnly(Side.CLIENT)
public final class RenderSpiritWolf extends RenderWolf {

    // Keep this in sync with the alpha multiplier baked into spirit_wolf.png. The collar uses its own opaque texture.
    private static final float TEXTURE_OPACITY = 0.6F;
    private static final ResourceLocation TEXTURE = new ResourceLocation(
        UralteZauber.MODID,
        "textures/entity/spirit_wolf.png");

    private float currentPartialTicks;

    public RenderSpiritWolf() {
        super(new ModelWolf(), new ModelWolf(), 0.5F);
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
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }

    @Override
    protected void renderModel(EntityLivingBase entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch, float scale) {
        if (!(entity instanceof EntitySpiritWolf wolf) || entity.isInvisible()) {
            super.renderModel(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
            return;
        }

        float opacity = wolf.getOpacity(currentPartialTicks);
        bindEntityTexture(entity);
        GL11.glPushAttrib(
            GL11.GL_COLOR_BUFFER_BIT | GL11.GL_ENABLE_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        try {
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glAlphaFunc(GL11.GL_GREATER, 1 / 255F);
            GL11.glColor4f(1, 1, 1, opacity);
            GL11.glDepthMask(true);
            mainModel.render(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        } finally {
            GL11.glPopAttrib();
        }
    }

    @Override
    protected int shouldRenderPass(EntityWolf wolf, int pass, float partialTicks) {
        // Vanilla redraws a wet wolf with its own fully opaque wolf.png during pass zero. Besides stacking opacity,
        // that completely replaces the spirit texture whenever it rains or the wolf shakes off water.
        if (pass == 0 && wolf instanceof EntitySpiritWolf) {
            return -1;
        }
        int result = super.shouldRenderPass(wolf, pass, partialTicks);
        if (result <= 0 || !(wolf instanceof EntitySpiritWolf spiritWolf)) {
            return result;
        }

        float opacity = spiritWolf.getOpacity(partialTicks);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        if (pass == 1 && wolf.isTamed()) {
            float[] collar = EntitySheep.fleeceColorTable[wolf.getCollarColor()];
            GL11.glColor4f(collar[0], collar[1], collar[2], opacity * TEXTURE_OPACITY);
        } else {
            float shade = wolf.getBrightness(partialTicks) * wolf.getShadingWhileShaking(partialTicks);
            GL11.glColor4f(shade, shade, shade, opacity);
        }
        return result;
    }
}
