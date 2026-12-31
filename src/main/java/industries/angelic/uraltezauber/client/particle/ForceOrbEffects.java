package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.client.render.SpellColours;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Short sparkle in the Force Orb's colours and large-explosion Force Orb impact. */
@SideOnly(Side.CLIENT)
public final class ForceOrbEffects {

    private static final int SPARKLE_COUNT = 20;
    private static final double SPARKLE_RADIUS = 0.25;
    private static final int SPARKLE_LIFETIME = 6;

    /** The burst where an orb lands, {@code scale} times the size of its weakest form's. */
    public static void spawn(double x, double y, double z, float scale) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.theWorld;
        IIcon[] sparkleIcons = MagicMissileEffects.sparkleIcons();
        if (world == null || sparkleIcons[0] == null) {
            return;
        }

        float[] colour = SpellColours.colour(SpellIds.FORCE_ORB), glow = SpellColours.glow(SpellIds.FORCE_ORB);
        // A wider blast spreads further, with more sparkles to fill it
        double size = Float.isFinite(scale) && scale > 0 ? Math.min(16, scale) : 1;
        double radius = SPARKLE_RADIUS * size;
        int count = (int) Math.min(SPARKLE_COUNT * 4L, Math.round(SPARKLE_COUNT * size * size));
        for (int index = 0; index < count; index++) {
            double offsetX = (world.rand.nextDouble() * 2 - 1) * radius;
            double offsetY = (world.rand.nextDouble() * 2 - 1) * radius;
            double offsetZ = (world.rand.nextDouble() * 2 - 1) * radius;
            // Each sparkle somewhere from the colour to the glow
            float brightness = world.rand.nextFloat();
            float red = colour[0] + (glow[0] - colour[0]) * brightness;
            float green = colour[1] + (glow[1] - colour[1]) * brightness;
            float blue = colour[2] + (glow[2] - colour[2]) * brightness;
            minecraft.effectRenderer.addEffect(
                new EntityMagicSparkleFX(
                    world,
                    x + offsetX,
                    y + offsetY,
                    z + offsetZ,
                    offsetX,
                    offsetY,
                    offsetZ,
                    SPARKLE_LIFETIME,
                    sparkleIcons,
                    red,
                    green,
                    blue,
                    red,
                    green,
                    blue));
        }
        world.spawnParticle("largeexplode", x, y, z, 0, 0, 0);
    }

    private ForceOrbEffects() {}
}
