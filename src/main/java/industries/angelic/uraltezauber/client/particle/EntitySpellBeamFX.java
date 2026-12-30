package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.lwjgl.opengl.GL11;

import industries.angelic.uraltezauber.client.render.SoftProjectileRenderPass;
import industries.angelic.uraltezauber.client.render.WandCastingDiagnostics;
import industries.angelic.uraltezauber.common.compat.hand.CastingHand;

/** A continuous cross-beam with a soft radial falloff, composited against finished scene depth. */
public class EntitySpellBeamFX extends EntityFX implements SoftProjectileRenderPass.Renderer {

    private final double dx, dy, dz, length;
    final double width;
    private final float red, green, blue;
    private EntityPlayer wandCaster;
    private ResourceLocation wandSpell;
    private CastingHand wandHand;

    public void trackWand(EntityPlayer caster, ResourceLocation spell, CastingHand hand) {
        wandCaster = caster;
        wandSpell = spell;
        wandHand = hand;
    }

    public EntitySpellBeamFX(World world, Vec3 start, Vec3 end, int lifetime, double width, float red, float green,
        float blue) {
        super(world, start.xCoord, start.yCoord, start.zCoord);
        dx = end.xCoord - start.xCoord;
        dy = end.yCoord - start.yCoord;
        dz = end.zCoord - start.zCoord;
        length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        this.width = width;
        this.red = red;
        this.green = green;
        this.blue = blue;
        particleMaxAge = Math.max(1, lifetime);
        noClip = true;
        ignoreFrustumCheck = true;
        motionX = motionY = motionZ = 0;
        // The entire beam owns the visibility bounds, not only its origin near the caster.
        boundingBox.setBounds(
            Math.min(start.xCoord, end.xCoord) - width,
            Math.min(start.yCoord, end.yCoord) - width,
            Math.min(start.zCoord, end.zCoord) - width,
            Math.max(start.xCoord, end.xCoord) + width,
            Math.max(start.yCoord, end.yCoord) + width,
            Math.max(start.zCoord, end.zCoord) + width);
    }

    @Override
    public void onUpdate() {
        if (particleAge++ >= particleMaxAge) setDead();
    }

    @Override
    public void renderParticle(Tessellator t, float partial, float rx, float rz, float ryz, float rxy, float rxz) {
        SoftProjectileRenderPass.INSTANCE.enqueue(this, this);
    }

    @Override
    public int getFXLayer() {
        return 0;
    }

    @Override
    public void renderDeferred(Entity entity, float partial) {
        float fade = Math.max(0, 1 - (particleAge + partial) / particleMaxAge);
        double startX = posX, startY = posY, startZ = posZ;
        if (wandCaster != null && !wandCaster.isDead && wandCaster.worldObj == worldObj) {
            Vec3 tip = WandCastingDiagnostics.latestRenderedTip(wandCaster, wandSpell, wandHand);
            if (tip != null) {
                startX = tip.xCoord;
                startY = tip.yCoord;
                startZ = tip.zCoord;
            }
        }
        // Keep the authoritative endpoint fixed while the short-lived visual follows the rendered wand.
        double dx = posX + this.dx - startX, dy = posY + this.dy - startY, dz = posZ + this.dz - startZ;
        double length = wandCaster == null ? this.length : Math.sqrt(dx * dx + dy * dy + dz * dz);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(
                startX - RenderManager.renderPosX,
                startY - RenderManager.renderPosY,
                startZ - RenderManager.renderPosZ);
            GL11.glRotated(Math.toDegrees(Math.atan2(dx, dz)), 0, 1, 0);
            GL11.glRotated(-Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))), 1, 0, 0);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            var t = Tessellator.instance;
            t.startDrawingQuads();
            drawBeam(t, length, fade);
            t.draw();
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    void drawBeam(Tessellator t, double length, float fade) {
        drawSegment(t, 0, length, fade, fade);
    }

    final void drawSegment(Tessellator t, double start, double end, float startFade, float endFade) {
        for (int plane = 0; plane < 2; plane++) for (int strip = 0; strip < 32; strip++) {
            double a = (strip / 16.0 - 1) * width, b = ((strip + 1) / 16.0 - 1) * width;
            vertex(t, a, start, plane, startFade);
            vertex(t, b, start, plane, startFade);
            vertex(t, b, end, plane, endFade);
            vertex(t, a, end, plane, endFade);
        }
    }

    private void vertex(Tessellator t, double lateral, double z, int plane, float fade) {
        double normalized = Math.abs(lateral) / Math.max(.001, width);
        float alpha = (float) Math.exp(-normalized * normalized * 7) * (1 - (float) normalized) * fade;
        float core = (float) Math.exp(-normalized * normalized * 90) * .75F;
        t.setColorRGBA_F(red + (1 - red) * core, green + (1 - green) * core, blue + (1 - blue) * core, alpha);
        t.addVertex(plane == 0 ? lateral : 0, plane == 1 ? lateral : 0, z);
    }
}
