package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/** The last stretch of the column fades into a pool of light at the strike. */
final class CelestialSmiteFX extends EntitySpellBeamFX {

    static final int LIFETIME = 14;

    CelestialSmiteFX(World world, double x, double y, double z, double radius) {
        super(
            world,
            Vec3.createVectorHelper(x, Math.max(world.getActualHeight(), y + 16), z),
            Vec3.createVectorHelper(x, y, z),
            LIFETIME,
            .48 * radius,
            1,
            .75F,
            0);
    }

    @Override
    void drawBeam(Tessellator t, double length, float fade) {
        double blend = Math.min(length, width * .115);
        drawSegment(t, 0, length - blend, fade, fade);
        drawSegment(t, length - blend, length, fade, 0);

        // A short veil of gold bridges the last part of the beam at grazing angles.
        // In the beam's local coordinates Z points down and XY is parallel to the ground.
        double angle = Math.toRadians(net.minecraft.client.renderer.entity.RenderManager.instance.playerViewY);
        double dx = Math.cos(angle) * width * .62, dy = Math.sin(angle) * width * .62;
        for (int i = 0; i < 24; i++) for (int j = 0; j < 10; j++) {
            for (int corner = 0; corner < 4; corner++) {
                double x = (i + (corner == 1 || corner == 2 ? 1 : 0)) / 12.0 - 1;
                double y = (j + (corner >= 2 ? 1 : 0)) / 5.0 - 1;
                float light = intensity(x * x + y * y);
                t.setColorRGBA_F(1, .84F, .45F, light * fade);
                t.addVertex(dx * x, dy * x, length - (1 + y) * width * .155);
            }
        }
    }

    static float intensity(double distanceSquared) {
        double edge = Math.max(0, 1 - distanceSquared);
        return (float) (edge * edge * Math.exp(-5 * distanceSquared));
    }
}
