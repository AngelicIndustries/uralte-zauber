package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Dense flame burst for conjuring or dismissing a Flaming Axe. */
@SideOnly(Side.CLIENT)
public final class FlamingAxeEffects {

    public static void spawn(World world, EntityLivingBase caster, double x, double y, double z) {
        double centerX = caster == null ? x : caster.posX;
        double centerY = caster == null ? y + 1.3 : caster.boundingBox.minY + caster.getEyeHeight() - 0.5;
        double centerZ = caster == null ? z : caster.posZ;
        for (int index = 0; index < 24; index++) {
            world.spawnParticle(
                "flame",
                centerX + world.rand.nextDouble() * 2 - 1,
                centerY + world.rand.nextDouble(),
                centerZ + world.rand.nextDouble() * 2 - 1,
                0,
                0,
                0);
        }
    }

    private FlamingAxeEffects() {}
}
