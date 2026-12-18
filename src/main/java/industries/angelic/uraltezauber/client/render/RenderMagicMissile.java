package industries.angelic.uraltezauber.client.render;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.UralteZauber;

/**
 * Ports the 1.12 Magic Missile's full-bright, four-sided bolt renderer.
 */
@SideOnly(Side.CLIENT)
public final class RenderMagicMissile extends RenderUnlitCutoutProjectile {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        UralteZauber.MODID,
        "textures/entity/magic_missile.png");
    private static final float MODEL_SCALE = 0.05625f;
    private static final double LENGTH = 8;
    private static final double HALF_WIDTH = 4;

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

        Tessellator tessellator = Tessellator.instance;
        double maxU = 16 / 32.0;
        double maxV = 9 / 32.0;
        for (int side = 0; side < 4; side++) {
            GL11.glRotatef(90, 1, 0, 0);
            tessellator.startDrawingQuads();
            tessellator.setColorRGBA_F(1, 1, 1, 1);
            tessellator.addVertexWithUV(-LENGTH, -HALF_WIDTH, 0, 0, 0);
            tessellator.addVertexWithUV(LENGTH, -HALF_WIDTH, 0, maxU, 0);
            tessellator.addVertexWithUV(LENGTH, HALF_WIDTH, 0, maxU, maxV);
            tessellator.addVertexWithUV(-LENGTH, HALF_WIDTH, 0, 0, maxV);
            tessellator.draw();
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
