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
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.common.entity.EntityDarknessOrb;
import industries.angelic.uraltezauber.common.entity.EntityForceOrb;

/** Soft orb artwork, composited unlit over the finished world without writing a cutout into scene depth. */
@SideOnly(Side.CLIENT)
public final class RenderSoftOrb extends Render implements SoftProjectileRenderPass.Renderer {

    private static final Appearance FORCE = new Appearance("force_orb", 0.7F, ForceOrbMesh.VERTICES);
    // Unlike Force Orb, Darkness Orb already has fully transparent image borders. Retain its complete
    // original halo instead of applying Force Orb's radial crop/feather to unrelated artwork.
    private static final Appearance DARKNESS = new Appearance(
        "darkness_orb",
        0.6F,
        new ForceOrbMesh.Vertex[] { new ForceOrbMesh.Vertex(-0.5, -0.25, 0, 1, 1),
            new ForceOrbMesh.Vertex(0.5, -0.25, 1, 1, 1), new ForceOrbMesh.Vertex(0.5, 0.75, 1, 0, 1),
            new ForceOrbMesh.Vertex(-0.5, 0.75, 0, 0, 1) });

    public RenderSoftOrb() {
        shadowSize = 0;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        // Let vanilla perform its usual entity visibility/culling; don't scan the world's entities each frame.
        if (appearanceFor(entity.getClass()) != null) {
            SoftProjectileRenderPass.INSTANCE.enqueue(entity, this);
        }
    }

    @Override
    public void renderDeferred(Entity orb, float partialTicks) {
        Appearance appearance = appearanceFor(orb.getClass());
        double x = orb.lastTickPosX + (orb.posX - orb.lastTickPosX) * partialTicks - RenderManager.renderPosX;
        double y = orb.lastTickPosY + (orb.posY - orb.lastTickPosY) * partialTicks - RenderManager.renderPosY;
        double z = orb.lastTickPosZ + (orb.posZ - orb.lastTickPosZ) * partialTicks - RenderManager.renderPosZ;
        GL11.glPushMatrix();
        try {
            bindTexture(appearance.texture);
            GL11.glTranslated(x, y, z);
            float size = appearance.scale * ProjectileScale.of(orb);
            GL11.glScalef(size, size, size);
            GL11.glRotatef(180 - renderManager.playerViewY, 0, 1, 0);
            float pitch = Minecraft.getMinecraft().gameSettings.thirdPersonView == 2 ? renderManager.playerViewX
                : -renderManager.playerViewX;
            GL11.glRotatef(pitch, 1, 0, 0);

            Tessellator tessellator = Tessellator.instance;
            tessellator.startDrawingQuads();
            for (ForceOrbMesh.Vertex vertex : appearance.vertices) {
                tessellator.setColorRGBA_F(1, 1, 1, vertex.alpha());
                tessellator.addVertexWithUV(vertex.x(), vertex.y(), 0, vertex.u(), vertex.v());
            }
            tessellator.draw();
        } finally {
            GL11.glPopMatrix();
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        Appearance appearance = appearanceFor(entity.getClass());
        return appearance == null ? null : appearance.texture;
    }

    static Appearance appearanceFor(Class<? extends Entity> entityType) {
        if (entityType == EntityForceOrb.class) {
            return FORCE;
        }
        if (entityType == EntityDarknessOrb.class) {
            return DARKNESS;
        }
        return null;
    }

    static final class Appearance {

        final ResourceLocation texture;
        final float scale;
        final ForceOrbMesh.Vertex[] vertices;

        private Appearance(String textureName, float scale, ForceOrbMesh.Vertex[] vertices) {
            this.texture = new ResourceLocation(UralteZauber.MODID, "textures/entity/" + textureName + ".png");
            this.scale = scale;
            this.vertices = vertices;
        }
    }
}
