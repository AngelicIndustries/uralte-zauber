package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.client.render.BanishBlinkEffect;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Wizardry 1.12's Blink particles with a matching arrival flourish. */
@SideOnly(Side.CLIENT)
public final class BlinkEffects {

    private static final int PARTICLE_COUNT = 10;

    public static void spawnDeparture(World world, Entity caster, double x, double y, double z) {
        spawnPortalBurst(world, caster, x, y, z);
    }

    public static void spawnArrival(World world, Entity caster, double x, double y, double z) {
        spawnPortalBurst(world, caster, x, y, z);
        if (caster == Minecraft.getMinecraft().thePlayer) {
            BanishBlinkEffect.playEndermanPurple();
        }
    }

    private static void spawnPortalBurst(World world, Entity caster, double x, double y, double z) {
        double height = caster instanceof EntityPlayer ? 2 : caster == null ? 1.8 : caster.height;
        for (int index = 0; index < PARTICLE_COUNT; index++) {
            world.spawnParticle(
                "portal",
                x,
                y + height * world.rand.nextFloat(),
                z,
                world.rand.nextDouble() - 0.5,
                world.rand.nextDouble() - 0.5,
                world.rand.nextDouble() - 0.5);
        }
    }

    private BlinkEffects() {}
}
