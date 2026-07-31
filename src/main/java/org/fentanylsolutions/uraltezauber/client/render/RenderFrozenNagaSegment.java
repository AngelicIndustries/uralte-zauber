package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.common.statue.MultipartEntitySupport;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import twilightforest.TwilightForestMod;
import twilightforest.client.model.ModelTFNaga;
import twilightforest.entity.boss.EntityTFNagaSegment;

/** Replaces Twilight Forest's non-living Naga-segment renderer so a frozen Naga is one complete ice statue. */
@SideOnly(Side.CLIENT)
public final class RenderFrozenNagaSegment extends Render {

    private static final ResourceLocation NORMAL_TEXTURE = new ResourceLocation(
        TwilightForestMod.MODEL_DIR + "nagasegment.png");
    private final ModelBase model = new ModelTFNaga();

    public static void register() {
        RenderingRegistry.registerEntityRenderingHandler(EntityTFNagaSegment.class, new RenderFrozenNagaSegment());
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        GL11.glPushMatrix();
        try {
            GL11.glTranslatef((float) x, (float) y, (float) z);
            GL11.glRotatef(180 - MathHelper.wrapAngleTo180_float(yaw), 0, 1, 0);
            float pitch = entity.prevRotationPitch + (entity.rotationPitch - entity.prevRotationPitch) * partialTicks;
            GL11.glRotatef(pitch, 1, 0, 0);
            GL11.glScalef(-1, -1, 1);

            if (MultipartEntitySupport.belongsToFrozenOwner(entity)) {
                GL11.glEnable(GL12.GL_RESCALE_NORMAL);
                GL11.glEnable(GL11.GL_ALPHA_TEST);
                GL11.glAlphaFunc(GL11.GL_GREATER, 0.01F);
                GL11.glEnable(GL11.GL_BLEND);
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
                GL11.glDepthMask(true);
                GL11.glEnable(GL11.GL_CULL_FACE);
                FrozenEntityRenderer.bindIceTexture(model);
            } else {
                bindTexture(NORMAL_TEXTURE);
                GL11.glColor4f(1, 1, 1, 1);
            }
            model.render(entity, 0, 0, -0.1F, 0, 0, 0.0625F);
        } finally {
            FrozenEntityRenderer.resetTextureMatrix();
            GL11.glDepthMask(true);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL12.GL_RESCALE_NORMAL);
            GL11.glPopMatrix();
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return NORMAL_TEXTURE;
    }
}
