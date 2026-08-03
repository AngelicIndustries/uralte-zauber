package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.client.entity.EntityHealBuffFX;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Shared presentation used by Wizardry's generic caster-buff spells. */
@SideOnly(Side.CLIENT)
public final class BuffSpellEffects {

    public static void spawn(EntityLivingBase target, int particleCount, float red, float green, float blue) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = target.worldObj;
        if (MagicMissileEffects.sparkleIcons()[0] != null) {
            for (int index = 0; index < particleCount; index++) {
                double x = target.posX + world.rand.nextDouble() * 2 - 1;
                double y = target.boundingBox.minY + target.getEyeHeight() - 0.5 + world.rand.nextDouble();
                double z = target.posZ + world.rand.nextDouble() * 2 - 1;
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
                        red,
                        green,
                        blue,
                        red,
                        green,
                        blue));
            }
        }
        world.spawnEntityInWorld(new EntityHealBuffFX(world, target, packedColor(red, green, blue)));
    }

    private static int packedColor(float red, float green, float blue) {
        return Math.round(red * 255) << 16 | Math.round(green * 255) << 8 | Math.round(blue * 255);
    }

    private BuffSpellEffects() {}
}
