package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.client.render.SpellColours;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Portal and dark-magic ray used by Entrapment, the dark magic in the spell's colour. */
@SideOnly(Side.CLIENT)
final class EntrapmentEffects {

    private static final double PARTICLE_SPACING = 0.85;
    private static final double PARTICLE_JITTER = 0.1;

    static void spawn(Vec3 origin, Vec3 direction, double distance) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.theWorld;
        if (world == null) {
            return;
        }

        float[] colour = SpellColours.colour(SpellIds.ENTRAPMENT);
        for (double position = PARTICLE_SPACING; position <= distance; position += PARTICLE_SPACING) {
            double x = origin.xCoord + position * direction.xCoord
                + PARTICLE_JITTER * (world.rand.nextDouble() * 2 - 1);
            double y = origin.yCoord + position * direction.yCoord
                + PARTICLE_JITTER * (world.rand.nextDouble() * 2 - 1);
            double z = origin.zCoord + position * direction.zCoord
                + PARTICLE_JITTER * (world.rand.nextDouble() * 2 - 1);
            world.spawnParticle("portal", x, y - 0.5, z, 0, 0, 0);
            minecraft.effectRenderer.addEffect(new EntityDarkMagicFX(world, x, y, z, colour[0], colour[1], colour[2]));
        }
    }

    private EntrapmentEffects() {}
}
