package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.client.render.SpellColours;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Annular sparkle field from Wizardry's area-effect base, in Invigorating Presence's colour. */
@SideOnly(Side.CLIENT)
public final class InvigoratingPresenceEffects {

    private static final double PARTICLE_DENSITY = 0.65;
    private static final int MAX_PARTICLE_COUNT = 4096;

    public static void spawn(World world, double x, double y, double z, double radius) {
        if (world == null || radius < 0 || !Double.isFinite(radius) || MagicMissileEffects.sparkleIcons()[0] == null) {
            return;
        }
        int particleCount = Math
            .min(MAX_PARTICLE_COUNT, (int) Math.round(PARTICLE_DENSITY * Math.PI * radius * radius));
        float[] colour = SpellColours.colour(SpellIds.INVIGORATING_PRESENCE);
        for (int index = 0; index < particleCount; index++) {
            double distance = radius >= 1 ? 1 + world.rand.nextDouble() * (radius - 1)
                : world.rand.nextDouble() * radius;
            double angle = world.rand.nextDouble() * Math.PI * 2;
            Minecraft.getMinecraft().effectRenderer.addEffect(
                new EntityMagicSparkleFX(
                    world,
                    x + distance * Math.cos(angle),
                    y,
                    z + distance * Math.sin(angle),
                    0,
                    0.03,
                    0,
                    50,
                    MagicMissileEffects.sparkleIcons(),
                    colour[0],
                    colour[1],
                    colour[2],
                    colour[0],
                    colour[1],
                    colour[2]));
        }
    }

    private InvigoratingPresenceEffects() {}
}
