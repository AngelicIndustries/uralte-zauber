package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.common.entity.EntityPocketFurnace;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Idle embers, active flames, and the completion burst for Pocket Furnace. */
@SideOnly(Side.CLIENT)
public final class PocketFurnaceEffects {

    public static void spawnAmbient(EntityPocketFurnace furnace) {
        World world = furnace.worldObj;
        if (world == null) {
            return;
        }
        boolean cooking = furnace.isCooking();
        int interval = cooking ? 2 : 7;
        if (furnace.ticksExisted % interval != 0) {
            return;
        }
        double radius = furnace.getEffectRadius() * (0.35 + world.rand.nextDouble() * 0.45);
        double angle = world.rand.nextDouble() * Math.PI * 2;
        double x = furnace.posX + Math.cos(angle) * radius;
        double y = furnace.posY + 0.12 + world.rand.nextDouble() * 0.12;
        double z = furnace.posZ + Math.sin(angle) * radius;
        world.spawnParticle("flame", x, y, z, 0, cooking ? 0.025 : 0.008, 0);
        if (cooking && furnace.ticksExisted % 6 == 0) {
            world.spawnParticle(
                "smoke",
                furnace.posX + (world.rand.nextDouble() - 0.5) * 0.35,
                furnace.posY + 0.2,
                furnace.posZ + (world.rand.nextDouble() - 0.5) * 0.35,
                0,
                0.025,
                0);
        }
    }

    public static void spawnCompletion(EntityPocketFurnace furnace) {
        World world = furnace.worldObj;
        if (world == null) {
            return;
        }
        for (int particle = 0; particle < 14; particle++) {
            double angle = world.rand.nextDouble() * Math.PI * 2;
            double speed = 0.025 + world.rand.nextDouble() * 0.055;
            double x = furnace.posX + (world.rand.nextDouble() - 0.5) * 0.35;
            double y = furnace.posY + 0.12 + world.rand.nextDouble() * 0.22;
            double z = furnace.posZ + (world.rand.nextDouble() - 0.5) * 0.35;
            world.spawnParticle("flame", x, y, z, Math.cos(angle) * speed, 0.04, Math.sin(angle) * speed);
        }
        for (int particle = 0; particle < 5; particle++) {
            world.spawnParticle(
                "lava",
                furnace.posX + (world.rand.nextDouble() - 0.5) * 0.55,
                furnace.posY + 0.15 + world.rand.nextDouble() * 0.25,
                furnace.posZ + (world.rand.nextDouble() - 0.5) * 0.55,
                0,
                0,
                0);
        }
        for (int particle = 0; particle < 4; particle++) {
            world.spawnParticle(
                "smoke",
                furnace.posX + (world.rand.nextDouble() - 0.5) * 0.4,
                furnace.posY + 0.2,
                furnace.posZ + (world.rand.nextDouble() - 0.5) * 0.4,
                0,
                0.045,
                0);
        }
    }

    private PocketFurnaceEffects() {}
}
