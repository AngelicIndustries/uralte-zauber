package industries.angelic.uraltezauber.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.common.entity.EntityHomingSpark;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Unlit Homing Spark in the shared projectile pass, retaining its original additive flare. */
@SideOnly(Side.CLIENT)
public final class RenderHomingSpark extends Render implements SoftProjectileRenderPass.Renderer {

    private static final SpellSurfaceProgram SURFACE = new SpellSurfaceProgram("homing_spark");
    private static final float FLARE_SIZE = 1.45F;
    private static final ResourceLocation SPARK_TEXTURE = new ResourceLocation(
        UralteZauber.MODID,
        "textures/entity/spark.png");
    private static final ResourceLocation FLARE_TEXTURE = new ResourceLocation(
        UralteZauber.MODID,
        "textures/entity/light/flare.png");
    private static final float SCALE = 0.4F;

    public RenderHomingSpark() {
        shadowSize = 0;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        if (entity instanceof EntityHomingSpark) {
            SoftProjectileRenderPass.INSTANCE.enqueue(entity, this);
        }
    }

    @Override
    public void renderDeferred(Entity spark, float partialTicks) {
        double x = spark.lastTickPosX + (spark.posX - spark.lastTickPosX) * partialTicks - RenderManager.renderPosX;
        double y = spark.lastTickPosY + (spark.posY - spark.lastTickPosY) * partialTicks - RenderManager.renderPosY;
        double z = spark.lastTickPosZ + (spark.posZ - spark.lastTickPosZ) * partialTicks - RenderManager.renderPosZ;

        GL11.glPushAttrib(GL11.GL_COLOR_BUFFER_BIT);
        GL11.glPushMatrix();
        try {
            // Keep additive RGB, but leave the finished scene's alpha untouched like the other projectiles.
            OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO, GL11.GL_ONE);
            GL11.glTranslated(x, y, z);
            float size = SCALE * ProjectileScale.visible(spark);
            GL11.glScalef(size, size, size);
            GL11.glRotatef(180 - RenderManager.instance.playerViewY, 0, 1, 0);
            float pitch = Minecraft.getMinecraft().gameSettings.thirdPersonView == 2
                ? RenderManager.instance.playerViewX
                : -RenderManager.instance.playerViewX;
            GL11.glRotatef(pitch, 1, 0, 0);

            if (ShaderPackCompatibility.isShaderPackActive() && SURFACE.available()) {
                int previous = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
                try {
                    SURFACE.bind(SoftProjectileRenderPass.INSTANCE.animationSeconds(), GreyPulse.FADE);
                    SURFACE.uniform("dispel", GreyPulse.amount());
                    SURFACE.colour("colour", SpellColours.colour(SpellIds.HOMING_SPARK));
                    drawCenteredLayer(1, 1, 1, 1, FLARE_SIZE);
                } finally {
                    GL20.glUseProgram(previous);
                }
                return;
            }
            bindTexture(FLARE_TEXTURE);
            float[] colour = SpellColours.colour(SpellIds.HOMING_SPARK);
            drawCenteredLayer(colour[0], colour[1], colour[2], 0.72F, FLARE_SIZE);
            bindTexture(SPARK_TEXTURE);
            drawSparkLayer(1, 1, 1, 1);
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    private static void drawSparkLayer(float red, float green, float blue, float alpha) {
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.setColorRGBA_F(red, green, blue, alpha);
        tessellator.addVertexWithUV(-0.5, -0.25, 0, 0, 1);
        tessellator.addVertexWithUV(0.5, -0.25, 0, 1, 1);
        tessellator.addVertexWithUV(0.5, 0.75, 0, 1, 0);
        tessellator.addVertexWithUV(-0.5, 0.75, 0, 0, 0);
        tessellator.draw();
    }

    private static void drawCenteredLayer(float red, float green, float blue, float alpha, float size) {
        double halfSize = size * 0.5;
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.setColorRGBA_F(red, green, blue, alpha);
        tessellator.addVertexWithUV(-halfSize, 0.25 - halfSize, 0, 0, 1);
        tessellator.addVertexWithUV(halfSize, 0.25 - halfSize, 0, 1, 1);
        tessellator.addVertexWithUV(halfSize, 0.25 + halfSize, 0, 1, 0);
        tessellator.addVertexWithUV(-halfSize, 0.25 + halfSize, 0, 0, 0);
        tessellator.draw();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return SPARK_TEXTURE;
    }
}
