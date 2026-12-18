package industries.angelic.uraltezauber.client.render;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class RenderMagicArrow extends RenderUnlitCutoutProjectile {

    private static final float MODEL_SCALE = 0.05625F;

    private final ResourceLocation texture;
    private final boolean renderEnds;
    private final double length;
    private final double width;
    private final int pixelsLong;
    private final int pixelsWide;

    public RenderMagicArrow(ResourceLocation texture, double length, double width, int pixelsLong, int pixelsWide,
        boolean renderEnds) {
        this.texture = texture;
        this.length = length;
        this.width = width;
        this.pixelsLong = pixelsLong;
        this.pixelsWide = pixelsWide;
        this.renderEnds = renderEnds;
    }

    @Override
    protected void renderProjectile(Entity entity, float partialTicks) {
        GL11.glRotatef(
            entity.prevRotationYaw + (entity.rotationYaw - entity.prevRotationYaw) * partialTicks - 90,
            0,
            1,
            0);
        GL11.glRotatef(
            entity.prevRotationPitch + (entity.rotationPitch - entity.prevRotationPitch) * partialTicks,
            0,
            0,
            1);
        GL11.glRotatef(45, 1, 0, 0);
        float size = MODEL_SCALE * ProjectileScale.of(entity);
        GL11.glScalef(size, size, size);
        GL11.glTranslatef(-4, 0, 0);
        drawModel();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return texture;
    }

    private void drawModel() {
        Tessellator tessellator = Tessellator.instance;
        double maxU = pixelsLong / 32D;
        double maxV = pixelsWide / 32D;
        if (renderEnds) {
            drawQuad(
                tessellator,
                -7,
                -width,
                -width,
                -7,
                -width,
                width,
                -7,
                width,
                width,
                -7,
                width,
                -width,
                0,
                5 / 32D,
                5 / 32D,
                10 / 32D);
            drawQuad(
                tessellator,
                -7,
                width,
                -width,
                -7,
                width,
                width,
                -7,
                -width,
                width,
                -7,
                -width,
                -width,
                0,
                5 / 32D,
                5 / 32D,
                10 / 32D);
        }
        for (int side = 0; side < 4; side++) {
            GL11.glRotatef(90, 1, 0, 0);
            drawQuad(
                tessellator,
                -length,
                -width,
                0,
                length,
                -width,
                0,
                length,
                width,
                0,
                -length,
                width,
                0,
                0,
                0,
                maxU,
                maxV);
        }
    }

    private static void drawQuad(Tessellator tessellator, double x1, double y1, double z1, double x2, double y2,
        double z2, double x3, double y3, double z3, double x4, double y4, double z4, double minU, double minV,
        double maxU, double maxV) {
        tessellator.startDrawingQuads();
        tessellator.setColorRGBA_F(1, 1, 1, 1);
        tessellator.addVertexWithUV(x1, y1, z1, minU, minV);
        tessellator.addVertexWithUV(x2, y2, z2, maxU, minV);
        tessellator.addVertexWithUV(x3, y3, z3, maxU, maxV);
        tessellator.addVertexWithUV(x4, y4, z4, minU, maxV);
        tessellator.draw();
    }
}
