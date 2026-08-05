package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.client.render.FirebombShockwaves;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Official mint-green flash shown when a Force Arrow hits an entity or block. */
@SideOnly(Side.CLIENT)
public final class ForceArrowEffects {

    private static final float RED = 0.75F;
    private static final float GREEN = 1;
    private static final float BLUE = 0.85F;
    private static final float SCALE = 1.3F;
    private static final float REFRACTION_SCALE = 0.45F;

    public static void spawnImpact(World world, double x, double y, double z) {
        FirebombShockwaves.spawnFlash(world, x, y, z, RED, GREEN, BLUE, SCALE);
        FirebombShockwaves.spawn(world, x, y, z, REFRACTION_SCALE);
    }

    private ForceArrowEffects() {}
}
