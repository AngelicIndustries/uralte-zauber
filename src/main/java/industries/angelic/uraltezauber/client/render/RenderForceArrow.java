package industries.angelic.uraltezauber.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.common.entity.EntityForceArrow;

/** Original Force Arrow body and five expanding rings, drawn unlit in the shared soft-projectile pass. */
@SideOnly(Side.CLIENT)
public final class RenderForceArrow extends Render implements SoftProjectileRenderPass.Renderer {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "uraltezauber",
        "textures/entity/force_arrow.png");
    private final ForceArrowMesh mesh = new ForceArrowMesh();

    public RenderForceArrow() {
        shadowSize = 0;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        if (entity instanceof EntityForceArrow) {
            SoftProjectileRenderPass.INSTANCE.enqueue(entity, this);
        }
    }

    @Override
    public void renderDeferred(Entity arrow, float partialTicks) {
        double x = arrow.lastTickPosX + (arrow.posX - arrow.lastTickPosX) * partialTicks - RenderManager.renderPosX;
        double y = arrow.lastTickPosY + (arrow.posY - arrow.lastTickPosY) * partialTicks - RenderManager.renderPosY;
        double z = arrow.lastTickPosZ + (arrow.posZ - arrow.lastTickPosZ) * partialTicks - RenderManager.renderPosZ;
        float yaw = arrow.prevRotationYaw + (arrow.rotationYaw - arrow.prevRotationYaw) * partialTicks;
        float pitch = arrow.prevRotationPitch + (arrow.rotationPitch - arrow.prevRotationPitch) * partialTicks;
        float cameraPitch = Minecraft.getMinecraft().gameSettings.thirdPersonView == 2 ? -renderManager.playerViewX
            : renderManager.playerViewX;
        mesh.update(arrow.ticksExisted, partialTicks);
        mesh.sortForView(yaw, pitch, renderManager.playerViewY, cameraPitch);

        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_POLYGON_BIT);
        try {
            // Opposite windings provide both sides. Culling prevents each ring being alpha-blended twice.
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glCullFace(GL11.GL_BACK);
            GL11.glFrontFace(GL11.GL_CCW);
            bindTexture(TEXTURE);
            GL11.glTranslated(x, y, z);
            GL11.glRotatef(yaw - 90, 0, 1, 0);
            GL11.glRotatef(pitch, 0, 0, 1);
            GL11.glRotatef(180, 0, 1, 0);
            GL11.glRotatef(45, 1, 0, 0);
            // Widen the rings and fins more than the shaft.
            float power = ProjectileScale.visible(arrow) - 1;
            float width = ForceArrowMesh.MODEL_SCALE * (1 + .85F * power);
            GL11.glScalef(ForceArrowMesh.MODEL_SCALE * (1 + .32F * power), width, width);
            GL11.glTranslatef(-4, 0, 0);

            Tessellator tessellator = Tessellator.instance;
            tessellator.startDrawingQuads();
            for (int index = 0; index < mesh.count; index++) {
                ForceArrowMesh.Quad quad = mesh.quads[index];
                tessellator.setColorRGBA_F(1, 1, 1, quad.alpha);
                for (int vertex = 0; vertex < 4; vertex++) {
                    int offset = vertex * 3;
                    tessellator.addVertexWithUV(
                        quad.xyz[offset],
                        quad.xyz[offset + 1],
                        quad.xyz[offset + 2],
                        quad.u[vertex],
                        quad.v[vertex]);
                }
            }
            tessellator.draw();
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
