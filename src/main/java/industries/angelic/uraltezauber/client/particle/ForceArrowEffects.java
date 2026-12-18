package industries.angelic.uraltezauber.client.particle;

import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.client.render.FirebombShockwaves;
import industries.angelic.uraltezauber.client.render.SpellColours;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Flash in the Force Arrow's glow, shown when it hits an entity or block. */
@SideOnly(Side.CLIENT)
public final class ForceArrowEffects {

    private static final float SCALE = 1.3F;
    private static final float REFRACTION_SCALE = 0.45F;

    public static void spawnImpact(World world, double x, double y, double z) {
        float[] glow = SpellColours.glow(SpellIds.FORCE_ARROW);
        FirebombShockwaves.spawnFlash(world, x, y, z, glow[0], glow[1], glow[2], SCALE);
        FirebombShockwaves.spawn(world, x, y, z, REFRACTION_SCALE);
    }

    private ForceArrowEffects() {}
}
