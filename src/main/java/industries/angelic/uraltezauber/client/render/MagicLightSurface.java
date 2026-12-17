package industries.angelic.uraltezauber.client.render;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** The Light spell's glow under shader packs. One batch after the world, with scene depth intact. */
@SideOnly(Side.CLIENT)
final class MagicLightSurface implements TileEntityMagicLightRenderer.Ray {

    private static final SpellSurfaceProgram MATERIAL = new SpellSurfaceProgram("magic_light", "magic_light.vert");
    private static final List<MagicLightSurface> LIGHTS = new ArrayList<>();
    private static int count;

    private double x, y, z;
    private int seed;
    private float scale, age, dispel;

    private MagicLightSurface() {}

    static boolean available() {
        return MATERIAL.available();
    }

    static void add(double x, double y, double z, float scale, int seed, float age, float dispel) {
        if (count == LIGHTS.size()) LIGHTS.add(new MagicLightSurface());
        MagicLightSurface light = LIGHTS.get(count++);
        light.x = x;
        light.y = y;
        light.z = z;
        light.scale = scale;
        light.seed = seed;
        light.age = age;
        light.dispel = dispel;
    }

    static boolean isEmpty() {
        return count == 0;
    }

    static void clear() {
        count = 0;
    }

    /** SoftProjectileRenderPass owns the depth, blend and texture state. */
    static void draw(float time) {
        if (isEmpty()) return;
        int previous = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        try {
            // Screen blending keeps detail where several rays overlap on an already bright surface.
            OpenGlHelper.glBlendFunc(GL11.GL_ONE_MINUS_DST_COLOR, GL11.GL_ONE, GL11.GL_ZERO, GL11.GL_ONE);
            MATERIAL.bind(time, GreyPulse.FADE);
            MATERIAL.colour("colour", SpellColours.colour(SpellIds.LIGHT));
            MATERIAL.colour("glow", SpellColours.glow(SpellIds.LIGHT));
            Tessellator tess = Tessellator.instance;
            tess.startDrawing(GL11.GL_TRIANGLES);
            for (int i = 0; i < count; i++) LIGHTS.get(i)
                .emit(tess);
            tess.draw();
        } finally {
            GL20.glUseProgram(previous);
        }
    }

    private void emit(Tessellator tess) {
        // Blue selects the camera-facing flare. The rays have actual world-space vertices.
        tess.setColorRGBA_F(scale, dispel, 1, 1);
        tess.addVertexWithUV(x, y, z, 0, 0);
        tess.addVertexWithUV(x, y, z, 1, 0);
        tess.addVertexWithUV(x, y, z, 1, 1);
        tess.addVertexWithUV(x, y, z, 0, 0);
        tess.addVertexWithUV(x, y, z, 1, 1);
        tess.addVertexWithUV(x, y, z, 0, 1);
        tess.setColorRGBA_F(scale, dispel, 0, 1);
        TileEntityMagicLightRenderer.forEachRay(seed, age, this);
    }

    @Override
    public void draw(int tilt, int roll, double firstAngle, double secondAngle) {
        double a = Math.toRadians(tilt), b = Math.toRadians(roll);
        double sinX = Math.sin(a), cosX = Math.cos(a), sinZ = Math.sin(b), cosZ = Math.cos(b);
        Tessellator.instance.addVertexWithUV(x, y, z, 0, 0);
        tip(firstAngle, sinX, cosX, sinZ, cosZ, -1);
        tip(secondAngle, sinX, cosX, sinZ, cosZ, 1);
    }

    // Apply the original Z rotation, then X, without a separate matrix and draw call per wedge.
    private void tip(double angle, double sinX, double cosX, double sinZ, double cosZ, int side) {
        double radius = 0.55 * scale;
        double u = radius * Math.sin(angle), v = radius * Math.cos(angle);
        Tessellator.instance
            .addVertexWithUV(x + u * cosZ, y + u * sinZ * cosX - v * sinX, z + u * sinZ * sinX + v * cosX, 1, side);
    }
}
