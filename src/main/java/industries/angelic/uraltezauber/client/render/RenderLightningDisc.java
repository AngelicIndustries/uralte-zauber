package industries.angelic.uraltezauber.client.render;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.common.entity.EntityLightningDisc;

/** Original horizontal Lightning Disc, drawn unlit with a soft fringe in the shared projectile pass. */
@SideOnly(Side.CLIENT)
public final class RenderLightningDisc extends Render implements SoftProjectileRenderPass.Renderer {

    static final float SCALE = 2;
    static final double Y_OFFSET = 0.01;
    private static final float ROTATION_DEGREES_PER_TICK = 8;
    static final ResourceLocation TEXTURE = new ResourceLocation(
        UralteZauber.MODID,
        "textures/entity/lightning_disc.png");

    public RenderLightningDisc() {
        shadowSize = 0;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        if (entity instanceof EntityLightningDisc) {
            SoftProjectileRenderPass.INSTANCE.enqueue(entity, this);
        }
    }

    @Override
    public void renderDeferred(Entity entity, float partialTicks) {
        double x = entity.lastTickPosX + (entity.posX - entity.lastTickPosX) * partialTicks - RenderManager.renderPosX;
        double y = entity.lastTickPosY + (entity.posY - entity.lastTickPosY) * partialTicks - RenderManager.renderPosY;
        double z = entity.lastTickPosZ + (entity.posZ - entity.lastTickPosZ) * partialTicks - RenderManager.renderPosZ;
        GL11.glPushMatrix();
        try {
            bindTexture(TEXTURE);
            GL11.glTranslated(x, y + Y_OFFSET, z);
            GL11.glRotatef(rotationAngle(entity.ticksExisted, partialTicks), 0, 1, 0);
            float size = SCALE * ProjectileScale.of(entity);
            GL11.glScalef(size, size, size);

            // Reuse the cached two-texel fringe taper, remapped from the orb's XY billboard to XZ.
            // The original sigil ring stays intact. A single surface with culling disabled (by the
            // shared pass) remains visible from below without blending duplicate faces.
            Tessellator tessellator = Tessellator.instance;
            tessellator.startDrawingQuads();
            for (ForceOrbMesh.Vertex vertex : ForceOrbMesh.VERTICES) {
                tessellator.setColorRGBA_F(1, 1, 1, vertex.alpha());
                tessellator.addVertexWithUV(vertex.x(), 0, localZ(vertex), vertex.u(), vertex.v());
            }
            tessellator.draw();
        } finally {
            GL11.glPopMatrix();
        }
    }

    static float rotationAngle(int ticks, float partialTicks) {
        return (ticks + partialTicks) * ROTATION_DEGREES_PER_TICK;
    }

    static double localZ(ForceOrbMesh.Vertex vertex) {
        return 0.25 - vertex.y();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
