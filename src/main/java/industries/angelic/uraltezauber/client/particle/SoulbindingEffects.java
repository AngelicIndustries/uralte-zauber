package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.util.IIcon;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.client.render.SpellColours;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Paired dark-magic ray in the spell's colour and a shade of it, with sparkles in its glow. */
@SideOnly(Side.CLIENT)
final class SoulbindingEffects {

    private static final double PARTICLE_SPACING = 0.85;
    private static final double PARTICLE_JITTER = 0.1;

    static void spawn(Vec3 origin, Vec3 direction, double distance) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.theWorld;
        IIcon[] sparkleIcons = MagicMissileEffects.sparkleIcons();
        if (world == null || sparkleIcons[0] == null) {
            return;
        }

        float[] colour = SpellColours.colour(SpellIds.CURSE_OF_SOULBINDING),
            glow = SpellColours.glow(SpellIds.CURSE_OF_SOULBINDING);
        for (double position = PARTICLE_SPACING; position <= distance; position += PARTICLE_SPACING) {
            double x = origin.xCoord + position * direction.xCoord
                + PARTICLE_JITTER * (world.rand.nextDouble() * 2 - 1);
            double y = origin.yCoord + position * direction.yCoord
                + PARTICLE_JITTER * (world.rand.nextDouble() * 2 - 1);
            double z = origin.zCoord + position * direction.zCoord
                + PARTICLE_JITTER * (world.rand.nextDouble() * 2 - 1);
            minecraft.effectRenderer.addEffect(new EntityDarkMagicFX(world, x, y, z, colour[0], colour[1], colour[2]));
            minecraft.effectRenderer.addEffect(
                new EntityDarkMagicFX(world, x, y, z, colour[0] * 0.25F, colour[1] * 0.25F, colour[2] * 0.25F));
            minecraft.effectRenderer.addEffect(
                new EntityMagicSparkleFX(
                    world,
                    x,
                    y,
                    z,
                    0,
                    0,
                    0,
                    12 + world.rand.nextInt(8),
                    sparkleIcons,
                    glow[0],
                    glow[1],
                    glow[2],
                    glow[0],
                    glow[1],
                    glow[2]));
        }
    }

    private SoulbindingEffects() {}
}
