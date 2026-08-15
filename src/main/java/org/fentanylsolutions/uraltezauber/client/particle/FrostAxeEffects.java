package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.IIcon;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Full-bright snow effects for conjuring, dismissing, and moving a Frost Axe. */
@SideOnly(Side.CLIENT)
public final class FrostAxeEffects {

    public static void spawn(World world, EntityLivingBase caster, double x, double y, double z) {
        double centerX = caster == null ? x : caster.posX;
        double centerY = caster == null ? y + 1.3 : caster.boundingBox.minY + caster.getEyeHeight() - 0.5;
        double centerZ = caster == null ? z : caster.posZ;
        for (int index = 0; index < 24; index++) {
            addSnow(
                world,
                centerX + world.rand.nextDouble() * 2 - 1,
                centerY + world.rand.nextDouble(),
                centerZ + world.rand.nextDouble() * 2 - 1,
                0,
                0,
                0,
                16 + world.rand.nextInt(10),
                1);
        }
    }

    public static void spawnTrail(World world, Vec3 position) {
        if (world == null || position == null) {
            return;
        }
        addSnow(
            world,
            position.xCoord,
            position.yCoord,
            position.zCoord,
            0,
            0.005,
            0,
            10 + world.rand.nextInt(4),
            0.5F);
    }

    private static void addSnow(World world, double x, double y, double z, double velocityX, double velocityY,
        double velocityZ, int lifetime, float scale) {
        IIcon icon = FrostRayEffects.randomSnowIcon(world);
        if (icon == null) {
            return;
        }
        EntityMagicSnowFX particle = new EntityMagicSnowFX(
            world,
            x,
            y,
            z,
            velocityX,
            velocityY,
            velocityZ,
            lifetime,
            icon).scale(scale);
        particle.setRBGColorF(0.55F, 0.85F, 1);
        Minecraft.getMinecraft().effectRenderer.addEffect(particle);
    }

    private FrostAxeEffects() {}
}
