package industries.angelic.uraltezauber.client.particle;

import java.nio.FloatBuffer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import industries.angelic.uraltezauber.common.compat.hand.PlayerHandCompat;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** A white-hot beam with an orange rim. */
final class DisintegrationBeamFX extends EntitySpellBeamFX {

    private static final FloatBuffer VIEW = BufferUtils.createFloatBuffer(16);
    private final float radius;
    private final boolean local;

    private DisintegrationBeamFX(World world, Vec3 start, Vec3 end, float power, boolean local) {
        super(world, start, end, 4 + Math.round(3 * power), radius(power), 1, .3F, 0);
        radius = radius(power);
        this.local = local;
    }

    static float radius(float power) {
        return .105F + power * (.54F + .21F * power);
    }

    static void spawn(Minecraft mc, World world, Vec3 origin, Vec3 direction, double distance, float scale,
        boolean local) {
        float power = (scale - 1) * .5F;
        Vec3 end = origin
            .addVector(direction.xCoord * distance, direction.yCoord * distance, direction.zCoord * distance);
        var beam = new DisintegrationBeamFX(world, origin, end, power, local);
        if (local) beam.trackWand(mc.thePlayer, SpellIds.DISINTEGRATION, PlayerHandCompat.getActiveHand(mc.thePlayer));
        mc.effectRenderer.addEffect(beam);
    }

    @Override
    void drawBeam(Tessellator t, double length, float fade) {
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        float light = Math.min(1, fade * 2);
        double width = radius * light;
        if (local && Minecraft.getMinecraft().gameSettings.thirdPersonView == 0) {
            // The wand is inches from the eye. Keep both edges parallel on screen while retaining scene depth.
            VIEW.clear();
            GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, VIEW);
            double startDepth = -VIEW.get(14);
            double endDepth = startDepth - length * VIEW.get(10);
            double x = VIEW.get(6), y = -VIEW.get(2);
            double norm = Math.hypot(x, y);
            if (startDepth > 0 && endDepth > 0 && norm > 1e-6) {
                // This axis lies in the screen plane, so both edges have the same depth as the centre.
                double size = width / 8;
                ribbon(t, length, light, x / norm, y / norm, size * startDepth, size * endDepth);
                return;
            }
        }
        ribbon(t, length, light, 1, 0, width, width);
        ribbon(t, length, light, 0, 1, width, width);
    }

    private static void ribbon(Tessellator t, double length, float light, double x, double y, double start,
        double end) {
        for (int strip = -16; strip < 16; strip++) {
            vertex(t, x, y, strip, start, 0, light);
            vertex(t, x, y, strip + 1, start, 0, light);
            vertex(t, x, y, strip + 1, end, length, light);
            vertex(t, x, y, strip, end, length, light);
        }
    }

    private static void vertex(Tessellator t, double x, double y, int strip, double width, double z, float light) {
        float r = Math.abs(strip) / 16F;
        float core = Math.max(0, Math.min(1, (.25F - r) * 10));
        float gold = Math.max(0, Math.min(1, (.50F - r) * 4));
        float edge = Math.min(1, (1 - r) * 1.6F);
        t.setColorRGBA_F(1, .14F + .72F * gold + .14F * core, .9F * core, light * edge * edge);
        double offset = strip * width / 16;
        t.addVertex(x * offset, y * offset, z);
    }
}
