package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Official paired violet and dark-purple burst around a Mind Control target's eyes. */
@SideOnly(Side.CLIENT)
public final class MindControlEffects {

    private static final int PARTICLE_PAIRS = 10;
    private static final double SPREAD = 0.25;

    public static void spawn(EntityLivingBase target) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.theWorld;
        if (world == null) {
            return;
        }
        for (int index = 0; index < PARTICLE_PAIRS; index++) {
            add(world, minecraft, target, 0.8F, 0.2F, 1);
            add(world, minecraft, target, 0.2F, 0.04F, 0.25F);
        }
    }

    private static void add(World world, Minecraft minecraft, EntityLivingBase target, float red, float green,
        float blue) {
        minecraft.effectRenderer.addEffect(
            new EntityDarkMagicFX(
                world,
                target.posX + (world.rand.nextDouble() * 2 - 1) * SPREAD,
                target.posY + target.getEyeHeight() + (world.rand.nextDouble() * 2 - 1) * SPREAD,
                target.posZ + (world.rand.nextDouble() * 2 - 1) * SPREAD,
                red,
                green,
                blue));
    }

    private MindControlEffects() {}
}
