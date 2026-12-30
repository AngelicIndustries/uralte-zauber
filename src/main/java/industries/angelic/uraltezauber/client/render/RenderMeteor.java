package industries.angelic.uraltezauber.client.render;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import industries.angelic.uraltezauber.common.entity.EntityMeteor;

public final class RenderMeteor extends RenderUnlitCutoutProjectile {

    private static final ResourceLocation TEXTURE = new ResourceLocation("uraltezauber:textures/entity/meteor.png");
    private static final double[][] FACES = { { -1, -1, -1, -1, 1, -1, 1, 1, -1, 1, -1, -1 },
        { 1, -1, 1, 1, 1, 1, -1, 1, 1, -1, -1, 1 }, { -1, -1, 1, -1, 1, 1, -1, 1, -1, -1, -1, -1 },
        { 1, -1, -1, 1, 1, -1, 1, 1, 1, 1, -1, 1 }, { -1, 1, -1, -1, 1, 1, 1, 1, 1, 1, 1, -1 },
        { -1, -1, 1, -1, -1, -1, 1, -1, -1, 1, -1, 1 } };

    @Override
    protected void renderProjectile(Entity entity, float partial) {
        float size = ((EntityMeteor) entity).visualSize();
        // The ring launches its meteor from the caster's eyes.
        if (renderManager.options.thirdPersonView == 0)
            size = ProjectileScale.atDistance(size, renderManager.livingPlayer.getDistanceToEntity(entity));
        GL11.glScalef(size, size, size);
        GL11.glTranslatef(0, 0.49F, 0);
        GL11.glRotatef((entity.ticksExisted + partial) * 2, 0.5F, 1, 0.3F);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setColorOpaque_F(1, 1, 1);
        for (double[] face : FACES) for (int corner = 0; corner < 4; corner++) t.addVertexWithUV(
            face[corner * 3] * 0.49,
            face[corner * 3 + 1] * 0.49,
            face[corner * 3 + 2] * 0.49,
            corner < 2 ? 0 : 1,
            corner == 0 || corner == 3 ? 1 : 0);
        t.draw();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
