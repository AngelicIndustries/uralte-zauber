package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Wizardry's generic ten-sparkle conjuration burst. */
@SideOnly(Side.CLIENT)
public final class ConjurationEffects {

    public static void spawn(EntityLivingBase caster) {
        if (MagicMissileEffects.sparkleIcons()[0] == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = caster.worldObj;
        for (int index = 0; index < 10; index++) {
            double x = caster.posX + world.rand.nextDouble() * 2 - 1;
            double y = caster.posY + caster.getEyeHeight() - 0.5 + world.rand.nextDouble();
            double z = caster.posZ + world.rand.nextDouble() * 2 - 1;
            minecraft.effectRenderer.addEffect(
                new EntityMagicSparkleFX(
                    world,
                    x,
                    y,
                    z,
                    0,
                    0.1,
                    0,
                    48 + world.rand.nextInt(12),
                    MagicMissileEffects.sparkleIcons(),
                    0.7F,
                    0.9F,
                    1,
                    0.7F,
                    0.9F,
                    1));
        }
    }

    private ConjurationEffects() {}
}
