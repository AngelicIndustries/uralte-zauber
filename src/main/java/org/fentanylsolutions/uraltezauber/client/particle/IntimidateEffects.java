package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Official cluster of dark-red magic particles around the caster's head. */
@SideOnly(Side.CLIENT)
public final class IntimidateEffects {

    private static final int PARTICLE_COUNT = 30;

    public static void spawn(World world, EntityLivingBase caster, double x, double y, double z) {
        Minecraft minecraft = Minecraft.getMinecraft();
        double originX = caster == null ? x : caster.posX;
        double originY = caster == null ? y : caster.posY + caster.getEyeHeight();
        double originZ = caster == null ? z : caster.posZ;
        for (int index = 0; index < PARTICLE_COUNT; index++) {
            minecraft.effectRenderer.addEffect(
                new EntityDarkMagicFX(
                    world,
                    originX - 1 + world.rand.nextDouble() * 2,
                    originY - 0.25 + world.rand.nextDouble() * 0.5,
                    originZ - 1 + world.rand.nextDouble() * 2,
                    0.9F,
                    0.1F,
                    0));
        }
    }

    private IntimidateEffects() {}
}
