package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.uraltezauber.client.particle.SnareEffects;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandCompat;
import org.fentanylsolutions.uraltezauber.common.entity.EntityGrappleTether;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.lwjgl.opengl.GL11;

/** A stable, growing leafy stem. Six texture batches regardless of vine length; no per-frame geometry cache. */
public final class RenderGrappleTether extends Render implements SoftProjectileRenderPass.Renderer {

    private static final ResourceLocation STEM = new ResourceLocation("uraltezauber:textures/particle/vine.png");
    private static final ResourceLocation[] LEAVES = new ResourceLocation[5];
    static {
        for (int i = 0; i < LEAVES.length; i++)
            LEAVES[i] = new ResourceLocation("uraltezauber:textures/particle/vine_leaf_" + i + ".png");
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        SoftProjectileRenderPass.INSTANCE.enqueue(entity, this);
    }

    @Override
    public boolean writesDepth() {
        return true;
    }

    private static Vec3 origin(EntityGrappleTether tether, float partial) {
        if (tether.caster() instanceof EntityPlayer player && player == Minecraft.getMinecraft().thePlayer) {
            var hand = PlayerHandCompat.getActiveHand(player);
            Vec3 tip = WandCastingDiagnostics.latestRenderedTip(player, SpellIds.GRAPPLE, hand);
            if (tip != null) return tip;
            if (Minecraft.getMinecraft().gameSettings.thirdPersonView == 0)
                return WandCastingAnimations.firstPersonRayOrigin(player, hand, partial);
        }
        return tether.origin(partial);
    }

    @Override
    public void renderDeferred(Entity entity, float partial) {
        var tether = (EntityGrappleTether) entity;
        Vec3 start = origin(tether, partial), end = tether.endpoint(partial);
        double dx = end.xCoord - start.xCoord, dy = end.yCoord - start.yCoord, dz = end.zCoord - start.zCoord;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz),
            length = Math.min(distance, tether.extendedLength(partial));
        if (length < 1e-5) return;
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(
                start.xCoord - RenderManager.renderPosX,
                start.yCoord - RenderManager.renderPosY,
                start.zCoord - RenderManager.renderPosZ);
            GL11.glRotated(Math.toDegrees(Math.atan2(dx, dz)), 0, 1, 0);
            GL11.glRotated(-Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))), 1, 0, 0);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GREATER, 0.1F);
            GL11.glDepthMask(true);
            GL11.glDisable(GL11.GL_BLEND);
            var t = Tessellator.instance;
            bindTexture(STEM);
            t.startDrawingQuads();
            t.setColorRGBA_F(.2F, .65F, 0, 1);
            for (double z = 0; z < length; z += 1) {
                double stop = Math.min(z + 1, length);
                for (int side = 0; side < 4; side++) {
                    double a = Math.PI / 4 + side * Math.PI / 2, b = a + Math.PI / 2;
                    double ax = Math.cos(a) * .028284, ay = Math.sin(a) * .028284, bx = Math.cos(b) * .028284,
                        by = Math.sin(b) * .028284;
                    t.addVertexWithUV(ax, ay, z, 0, side / 16.0);
                    t.addVertexWithUV(bx, by, z, 0, (side + 1) / 16.0);
                    t.addVertexWithUV(bx, by, stop, stop - z, (side + 1) / 16.0);
                    t.addVertexWithUV(ax, ay, stop, stop - z, side / 16.0);
                }
            }
            t.draw();
            for (int texture = 0; texture < LEAVES.length; texture++) {
                bindTexture(LEAVES[texture]);
                t.startDrawingQuads();
                for (int leaf = 0; leaf * .5 < length; leaf++) {
                    long bits = leafSeed(tether.getVineSeed(), leaf);
                    if ((bits & 0x7fffffffL) % 5 != texture) continue;
                    double angle = ((bits >>> 32) & 3) * Math.PI / 2, c = Math.cos(angle), s = Math.sin(angle);
                    float shade = ((bits >>> 40) & 255) / 255F * .22F - .11F;
                    t.setColorRGBA_F(Math.max(0, .2F + shade), .65F + shade, Math.max(0, shade), 1);
                    double z = leaf * .5 + .1, growth = Math.min(1, Math.max(0, length - z) / .32), w = .32 * growth;
                    t.addVertexWithUV(0, 0, z, 0, 0);
                    t.addVertexWithUV(c * w, s * w, z, 1, 0);
                    t.addVertexWithUV((c - s) * w, (s + c) * w, z, 1, 1);
                    t.addVertexWithUV(-s * w, c * w, z, 0, 1);
                }
                t.draw();
            }
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    private static long leafSeed(long seed, int index) {
        long x = seed + index * 0x9e3779b97f4a7c15L;
        x = (x ^ (x >>> 30)) * 0xbf58476d1ce4e5b9L;
        x = (x ^ (x >>> 27)) * 0x94d049bb133111ebL;
        return x ^ (x >>> 31);
    }

    public static void release(EntityGrappleTether tether) {
        Vec3 start = origin(tether, 1), end = tether.endpoint(1);
        double distance = start.distanceTo(end);
        if (distance < 1e-5) return;
        double length = Math.min(distance, tether.extendedLength(1));
        for (double d = .5; d < length; d += 1.5) {
            double f = d / distance;
            SnareEffects.spawnDartLeaf(
                start.xCoord + (end.xCoord - start.xCoord) * f,
                start.yCoord + (end.yCoord - start.yCoord) * f,
                start.zCoord + (end.zCoord - start.zCoord) * f,
                25 + tether.worldObj.rand.nextInt(5));
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return STEM;
    }
}
