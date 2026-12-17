package industries.angelic.uraltezauber.compat.roguelike;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderWorldLastEvent;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.client.render.ArcaneLockSealRenderer;
import industries.angelic.uraltezauber.client.render.ShaderPackCompatibility;
import industries.angelic.uraltezauber.client.render.SpellColours;
import industries.angelic.uraltezauber.common.magic.MagicElement;

@SideOnly(Side.CLIENT)
public final class TrialRenderer {

    private static final ResourceLocation SIGIL = new ResourceLocation(
        UralteZauber.MODID,
        "textures/entity/frost_sigil.png");
    private static final ResourceLocation PROTECTION = new ResourceLocation(
        "twilightforest",
        "textures/model/protectionbox.png");
    private final boolean twilight = Loader.isModLoaded("TwilightForest");

    @SubscribeEvent
    public void render(RenderWorldLastEvent event) {
        if (WizardTrial.active.isEmpty() || ShaderPackCompatibility.isShadowPass()) return;
        Minecraft mc = Minecraft.getMinecraft();
        double time = mc.theWorld.getTotalWorldTime() + event.partialTicks;
        int previous = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        GL11.glPushMatrix();
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_CURRENT_BIT
                | GL11.GL_TEXTURE_BIT);
        try {
            GL11.glTranslated(-RenderManager.renderPosX, -RenderManager.renderPosY, -RenderManager.renderPosZ);
            OpenGlHelper.setActiveTexture(OpenGlHelper.lightmapTexUnit);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_BLEND);
            OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO, GL11.GL_ONE);
            for (WizardTrial trial : WizardTrial.active) {
                if (trial.desk.getWorldObj() != mc.theWorld || trial.desk.isInvalid()
                    || trial.desk
                        .getDistanceFrom(RenderManager.renderPosX, RenderManager.renderPosY, RenderManager.renderPosZ)
                        > 4096)
                    continue;
                int rgb = SpellColours.rgb(MagicElement.fromName(trial.affinity));
                double circleAge = time - trial.started - WizardTrial.CIRCLE_DELAY;
                if (circleAge >= 0 && circleAge < 40 && trial.releasedAt < 0) summon(trial, rgb, circleAge);
                if (trial.sealedAt > 0) doors(trial, rgb, time);
                if (trial.releasedAt >= 0) continue;
                if (trial.sealedAt > 0) shell(trial, rgb, time - trial.sealedAt);
                double age = time - trial.struck;
                if (age >= 0 && age < 24) flash(trial, rgb, age);
            }
        } finally {
            GL11.glPopAttrib();
            OpenGlHelper.setActiveTexture(previous);
            GL11.glPopMatrix();
        }
    }

    private static void summon(WizardTrial trial, int rgb, double age) {
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_TEXTURE_BIT);
        try {
            // The pocket workbench's sigil grows to full size as the mage arrives.
            double radius = 1.325 * Math.pow(Math.min(1, age / 10), .4);
            float fade = (float) Math.min(1, (40 - age) / 14);
            GL11.glTranslated(trial.spawnX, trial.y + .02, trial.spawnZ);
            GL11.glRotated(age * 5, 0, 1, 0);
            bindMask(SIGIL);
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            t.setColorRGBA_I(rgb, (int) (255 * fade));
            t.addVertexWithUV(-radius, 0, radius, 0, 1);
            t.addVertexWithUV(radius, 0, radius, 1, 1);
            t.addVertexWithUV(radius, 0, -radius, 1, 0);
            t.addVertexWithUV(-radius, 0, -radius, 0, 0);
            t.draw();
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }

    // Keep the texture's alpha pattern and use the mage's element for its colour.
    private static void bindMask(ResourceLocation texture) {
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(texture);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_MODE, GL13.GL_COMBINE);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_COMBINE_RGB, GL11.GL_REPLACE);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_SOURCE0_RGB, GL13.GL_PRIMARY_COLOR);
    }

    private static void doors(WizardTrial trial, int rgb, double time) {
        double release = trial.releasedAt < 0 ? -1 : Math.max(0, time - trial.releasedAt);
        float fade = (float) Math.min(1, (WizardTrial.RELEASE_TICKS - release) / 12);
        if (fade <= 0) return;
        for (AxisAlignedBB gate : trial.seals) {
            GL11.glPushMatrix();
            try {
                GL11.glTranslated((gate.minX + gate.maxX) / 2, gate.minY + 1.5, (gate.minZ + gate.maxZ) / 2);
                if (gate.maxX - gate.minX < 1) GL11.glRotatef(90, 0, 1, 0);
                // Keep the shards in the doorway instead of flinging them through the walls.
                double scale = 2.72 / (1 + .095 * Math.max(0, release));
                GL11.glScaled(scale, scale, .38);
                ArcaneLockSealRenderer.drawWard(time, rgb, Math.max(0, time - trial.sealedAt), release, fade);
            } finally {
                GL11.glPopMatrix();
            }
        }
    }

    private void shell(WizardTrial trial, int rgb, double age) {
        GL11.glPushAttrib(GL11.GL_TEXTURE_BIT | GL11.GL_ENABLE_BIT);
        try {
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            if (twilight) bindMask(PROTECTION);
            else GL11.glDisable(GL11.GL_TEXTURE_2D);
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            t.setColorRGBA_I(rgb, twilight ? 160 : 32);
            for (AxisAlignedBB panel : trial.shell) drawPanel(t, panel, age);
            t.draw();
        } finally {
            GL11.glPopAttrib();
        }
    }

    // Draw once through the middle of each collision slab. World-aligned UVs meet at the door jambs.
    private static void drawPanel(Tessellator t, AxisAlignedBB p, double age) {
        boolean horizontal = p.maxY - p.minY < .5;
        boolean alongZ = p.maxX - p.minX < .5;
        for (int corner = 0; corner < 4; corner++) {
            boolean right = corner == 1 || corner == 2, top = corner >= 2;
            double u = alongZ ? (right ? p.maxZ : p.minZ) : (right ? p.maxX : p.minX);
            double v = horizontal ? (top ? p.maxZ : p.minZ) : (top ? p.maxY : p.minY);
            double x = alongZ ? (p.minX + p.maxX) / 2 : u;
            double y = horizontal ? (p.minY + p.maxY) / 2 : v;
            double z = horizontal ? v : alongZ ? u : (p.minZ + p.maxZ) / 2;
            t.addVertexWithUV(x, y, z, u / 3 + age * .012, v / 3 - age * .018);
        }
    }

    private void flash(WizardTrial trial, int rgb, double age) {
        GL11.glPushAttrib(GL11.GL_TEXTURE_BIT | GL11.GL_ENABLE_BIT);
        try {
            if (twilight) {
                bindMask(PROTECTION);
            } else GL11.glDisable(GL11.GL_TEXTURE_2D);
            float fade = (float) (1 - age / 24) * (twilight ? 1 : .22F);
            box(trial.x - 3.98, trial.y + .02, trial.z - 3.98, 8.96, 5.96, rgb, fade * .56F, age);
            box(trial.hitX - .015, trial.hitY - .015, trial.hitZ - .015, 1.03, 1.03, rgb, fade, age);
        } finally {
            GL11.glPopAttrib();
        }
    }

    private static void box(double x, double y, double z, double width, double height, int rgb, float alpha,
        double age) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setColorRGBA_I(rgb, (int) (255 * alpha));
        double u = age * .012, v = -age * .018, w = width / 3, h = height / 3;
        for (int side = 0; side < 2; side++) {
            double a = x + side * width, b = y + side * height, c = z + side * width;
            t.addVertexWithUV(a, y, z, u, v);
            t.addVertexWithUV(a, y, z + width, u + w, v);
            t.addVertexWithUV(a, y + height, z + width, u + w, v + h);
            t.addVertexWithUV(a, y + height, z, u, v + h);
            t.addVertexWithUV(x, y, c, u, v);
            t.addVertexWithUV(x + width, y, c, u + w, v);
            t.addVertexWithUV(x + width, y + height, c, u + w, v + h);
            t.addVertexWithUV(x, y + height, c, u, v + h);
            t.addVertexWithUV(x, b, z, u, v);
            t.addVertexWithUV(x + width, b, z, u + w, v);
            t.addVertexWithUV(x + width, b, z + width, u + w, v + w);
            t.addVertexWithUV(x, b, z + width, u, v + w);
        }
        t.draw();
    }
}
