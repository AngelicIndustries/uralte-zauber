package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntitySpellParticleFX;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class MindTrickEffects {

    private static final int PARTICLE_COUNT = 10;
    private static final double SPREAD = 0.25;

    public static void spawn(EntityLivingBase target) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.theWorld;
        if (world == null) {
            return;
        }
        for (int index = 0; index < PARTICLE_COUNT; index++) {
            EntitySpellParticleFX particle = new EntitySpellParticleFX(
                world,
                target.posX + (world.rand.nextDouble() * 2 - 1) * SPREAD,
                target.posY + target.getEyeHeight() + (world.rand.nextDouble() * 2 - 1) * SPREAD,
                target.posZ + (world.rand.nextDouble() * 2 - 1) * SPREAD,
                0,
                0,
                0);
            particle.setRBGColorF(0.8F, 0.2F, 1);
            minecraft.effectRenderer.addEffect(particle);
        }
    }

    private MindTrickEffects() {}
}
