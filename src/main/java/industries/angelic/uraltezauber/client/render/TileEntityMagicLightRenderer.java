package industries.angelic.uraltezauber.client.render;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.common.tile.TileEntityMagicLight;

@SideOnly(Side.CLIENT)
public final class TileEntityMagicLightRenderer extends TileEntitySpecialRenderer {

    private static final int RAY_COUNT = 30;
    private static final float FADE_TICKS = 10;
    private static final ResourceLocation FLARE_TEXTURE = new ResourceLocation(
        UralteZauber.MODID,
        "textures/entity/light/flare.png");
    private static final ResourceLocation RAY_TEXTURE = new ResourceLocation(
        UralteZauber.MODID,
        "textures/entity/light/ray.png");

    @Override
    public void renderTileEntityAt(TileEntity tileEntity, double x, double y, double z, float partialTicks) {
        TileEntityMagicLight light = (TileEntityMagicLight) tileEntity;
        if (!light.isInitialized()) {
            return;
        }
        float scale = fadeScale(light, partialTicks);
        if (scale <= 0) {
            return;
        }

        if (ShaderPackCompatibility.isShadowPass()) return;
        if (ShaderPackCompatibility.isShaderPackActive() && MagicLightSurface.available()) {
            int seed = mix(light.xCoord, light.yCoord, light.zCoord);
            float pulse = DispelPreview.pulse(light.xCoord, light.yCoord, light.zCoord);
            MagicLightSurface.add(x + 0.5, y + 0.5, z + 0.5, scale, seed, light.getAgeTicks(partialTicks), pulse);
            return;
        }

        float previousLightX = OpenGlHelper.lastBrightnessX;
        float previousLightY = OpenGlHelper.lastBrightnessY;
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x + 0.5, y + 0.5, z + 0.5);
            GL11.glScalef(scale, scale, scale);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);
            // Keep depth testing enabled so terrain and entities occlude the
            // light. Only disable depth writes for the translucent effect.
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_BLEND);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            float pulse = DispelPreview.pulse(light.xCoord, light.yCoord, light.zCoord);
            if (pulse > 0) GreyPulse.begin(pulse);
            try {
                renderFlare();
                renderRays(light, partialTicks);
            } finally {
                if (pulse > 0) GreyPulse.end();
            }
        } finally {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, previousLightX, previousLightY);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    private void renderFlare() {
        GL11.glPushMatrix();
        try {
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            GL11.glRotatef(-RenderManager.instance.playerViewY, 0, 1, 0);
            GL11.glRotatef(RenderManager.instance.playerViewX, 1, 0, 0);
            bindTexture(FLARE_TEXTURE);
            GreyPulse.color(1, 1, 1, 0.9F);

            Tessellator tessellator = Tessellator.instance;
            tessellator.startDrawingQuads();
            tessellator.addVertexWithUV(-0.6, -0.6, 0, 0, 1);
            tessellator.addVertexWithUV(0.6, -0.6, 0, 1, 1);
            tessellator.addVertexWithUV(0.6, 0.6, 0, 1, 0);
            tessellator.addVertexWithUV(-0.6, 0.6, 0, 0, 0);
            tessellator.draw();
        } finally {
            GL11.glPopMatrix();
        }
    }

    private void renderRays(TileEntityMagicLight light, float partialTicks) {
        bindTexture(RAY_TEXTURE);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        float time = light.getAgeTicks(partialTicks);
        int positionSeed = mix(light.xCoord, light.yCoord, light.zCoord);
        // Light's colour at the tips, its glow at the centre
        float[] colour = SpellColours.colour(SpellIds.LIGHT), glow = SpellColours.glow(SpellIds.LIGHT);

        forEachRay(positionSeed, time, (tilt, roll, firstAngle, secondAngle) -> {
            GL11.glPushMatrix();
            try {
                GL11.glRotatef(tilt, 1, 0, 0);
                GL11.glRotatef(roll, 0, 0, 1);
                drawRayWedge(firstAngle, secondAngle, colour, glow);
            } finally {
                GL11.glPopMatrix();
            }
        });
    }

    interface Ray {

        void draw(int tilt, int roll, double firstAngle, double secondAngle);
    }

    /** Both renderers use the same planes and the same rotation at a given spell age. */
    static void forEachRay(int positionSeed, float time, Ray ray) {
        for (int index = 0; index < RAY_COUNT; index++) {
            int first = mix(positionSeed, index, 0x45D9F3B);
            int second = mix(positionSeed, index, 0x119DE1F3);
            float slice = 20 + positiveMod(first, 10);
            float angle = time + index * 40;
            double firstAngle = Math.toRadians(angle);
            double secondAngle = Math.toRadians(angle - slice);

            ray.draw(positiveMod(first, 360), positiveMod(second, 360), firstAngle, secondAngle);
        }
    }

    private static void drawRayWedge(double firstAngle, double secondAngle, float[] colour, float[] glow) {
        double radius = 0.55;
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawing(GL11.GL_TRIANGLE_STRIP);
        tessellator.setColorRGBA_F(glow[0], glow[1], glow[2], 0);
        tessellator.addVertexWithUV(0, 0, 0, 0, 0);
        tessellator.addVertexWithUV(0, 0, 0, 0, 1);
        tessellator.setColorRGBA_F(colour[0], colour[1], colour[2], 0.65F);
        tessellator.addVertexWithUV(radius * Math.sin(firstAngle), 0, radius * Math.cos(firstAngle), 1, 0);
        tessellator.addVertexWithUV(radius * Math.sin(secondAngle), 0, radius * Math.cos(secondAngle), 1, 1);
        tessellator.draw();
    }

    private static float fadeScale(TileEntityMagicLight light, float partialTicks) {
        float scale = Math.min(1, light.getAgeTicks(partialTicks) / FADE_TICKS);
        if (!light.isPermanent()) {
            scale = Math.min(scale, light.getRemainingTicks(partialTicks) / FADE_TICKS);
        }
        return Math.max(0, scale);
    }

    private static int mix(int first, int second, int third) {
        int value = first * 0x1F1F1F1F ^ second * 0x45D9F3B ^ third;
        value ^= value >>> 16;
        value *= 0x45D9F3B;
        return value ^ value >>> 16;
    }

    private static int positiveMod(int value, int modulus) {
        int result = value % modulus;
        return result < 0 ? result + modulus : result;
    }
}
