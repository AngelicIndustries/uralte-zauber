package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.client.render.SoftProjectileRenderPass;
import industries.angelic.uraltezauber.common.compat.hand.PlayerHandCompat;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** One short-lived packet of ice, in coordinates along the wand-to-hit segment. */
final class FrostStreamFX extends EntitySpellBeamFX {

    private final boolean ray, wall;
    private final float scale;

    private FrostStreamFX(World world, Vec3 start, Vec3 end, ResourceLocation spell, float scale) {
        super(world, start, end, 4, .17 * scale, .12F, .68F, 1);
        this.scale = scale;
        ray = SpellIds.FROST_RAY.equals(spell);
        wall = SpellIds.WALL_OF_FROST.equals(spell);
    }

    static void spawn(ResourceLocation id, Vec3 origin, Vec3 direction, double distance, float scale, boolean local) {
        var mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || distance <= .01) return;
        var end = origin
            .addVector(direction.xCoord * distance, direction.yCoord * distance, direction.zCoord * distance);
        var stream = new FrostStreamFX(mc.theWorld, origin, end, id, scale);
        if (local) stream.trackWand(mc.thePlayer, id, PlayerHandCompat.getActiveHand(mc.thePlayer));
        mc.effectRenderer.addEffect(stream);
    }

    @Override
    void drawBeam(Tessellator t, double length, float fade) {
        if (fade <= 0 || length < .01) return;
        if (ray) drawSegment(t, 0, length, fade, fade);
        double time = SoftProjectileRenderPass.INSTANCE.animationSeconds();
        // Index from the wand. Shortening a ray against a wall clips the existing stream
        // instead of redistributing every shard when the caster moves the crosshair.
        double density = ray ? 4 : wall ? 3.6 : 12;
        double travel = time * density * (ray ? 16 : wall ? 8 : 5);
        int first = (int) Math.floor(travel);
        int count = Math.min(320, (int) Math.ceil(length * density));
        for (int i = 0; i < count; i++) {
            int index = i - first;
            double phase = index * 2.4;
            double z = (index + travel + .23 * Math.sin(phase)) / density;
            if (z <= 0 || z >= length) continue;
            double envelope = Math.min(1, Math.min(z, length - z) * 1.8);
            double size = scale * (.77 + .23 * Math.sin(index * 31.3)) * envelope;
            if (ray) {
                // Straight, fine needles travelling alongside the cold core.
                double offset = size * .094;
                shard(
                    t,
                    offset * Math.cos(phase),
                    offset * Math.sin(phase),
                    z,
                    phase,
                    .018 * size,
                    Math.min(.46 * envelope, .16 * scale),
                    .36F,
                    .83F,
                    1,
                    fade);
            } else if (wall) {
                // Chunky, tumbling facets echo the ice which forms at the end of the cast.
                double offset = size * .135;
                shard(
                    t,
                    offset * Math.cos(phase),
                    offset * Math.sin(phase),
                    z,
                    phase + time * 5,
                    .099 * size,
                    Math.min(.37 * envelope, .18 * size),
                    .17F,
                    .47F,
                    1,
                    fade);
            } else {
                // Two loose strands of wind-blown frost.
                double angle = z * 2.6 - time * 8 + (index & 1) * Math.PI + .28 * Math.sin(phase);
                double offset = size * .135;
                shard(
                    t,
                    offset * Math.cos(angle),
                    offset * Math.sin(angle),
                    z,
                    angle,
                    .045 * size,
                    Math.min(.08 * size, .45 * envelope),
                    .36F,
                    .98F,
                    .9F,
                    fade);
            }
        }
    }

    private static void shard(Tessellator t, double x, double y, double z, double angle, double width, double length,
        float red, float green, float blue, float fade) {
        double dx = Math.cos(angle) * width, dy = Math.sin(angle) * width;
        for (int side = 0; side < 2; side++) {
            t.setColorRGBA_F(red, green, blue, .21F * fade);
            t.addVertex(x, y, z - length);
            t.setColorRGBA_F(red, green, blue, .96F * fade);
            t.addVertex(x + dx, y + dy, z);
            t.setColorRGBA_F(.86F, .98F, 1, fade);
            t.addVertex(x, y, z + length);
            t.setColorRGBA_F(red, green, blue, .5F * fade);
            t.addVertex(x - dx, y - dy, z);
            double swap = dx;
            dx = -dy;
            dy = swap;
        }
    }
}
