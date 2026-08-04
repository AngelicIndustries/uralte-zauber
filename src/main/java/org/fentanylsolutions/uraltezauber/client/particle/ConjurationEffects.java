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
        spawn(caster.worldObj, caster, caster.posX, caster.posY, caster.posZ);
    }

    /** Uses packet coordinates when the caster is not yet tracked by the receiving client. */
    public static void spawn(World world, EntityLivingBase caster, double x, double y, double z) {
        if (MagicMissileEffects.sparkleIcons()[0] == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        double centerX = caster == null ? x : caster.posX;
        double centerY = caster == null ? y + 1.3 : caster.posY + caster.getEyeHeight() - 0.5;
        double centerZ = caster == null ? z : caster.posZ;
        for (int index = 0; index < 10; index++) {
            double particleX = centerX + world.rand.nextDouble() * 2 - 1;
            double particleY = centerY + world.rand.nextDouble();
            double particleZ = centerZ + world.rand.nextDouble() * 2 - 1;
            minecraft.effectRenderer.addEffect(
                new EntityMagicSparkleFX(
                    world,
                    particleX,
                    particleY,
                    particleZ,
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
