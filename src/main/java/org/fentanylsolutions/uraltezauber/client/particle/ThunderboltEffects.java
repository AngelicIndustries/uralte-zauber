package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.common.entity.EntityThunderbolt;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class ThunderboltEffects {

    private static final double SMOKE_SPREAD = 0.1;

    public static void spawnTrail(EntityThunderbolt thunderbolt) {
        World world = thunderbolt.worldObj;
        IIcon[] animation = MagicMissileEffects.randomLightningAnimation(world.rand);
        if (animation[0] != null) {
            Minecraft.getMinecraft().effectRenderer.addEffect(
                new EntityMagicSparkFX(
                    world,
                    thunderbolt.posX,
                    thunderbolt.posY + thunderbolt.height / 2,
                    thunderbolt.posZ,
                    animation));
        }
        for (int index = 0; index < 4; index++) {
            world.spawnParticle(
                "smoke",
                thunderbolt.posX + (world.rand.nextDouble() * 2 - 1) * SMOKE_SPREAD,
                thunderbolt.posY + thunderbolt.height / 2 + (world.rand.nextDouble() * 2 - 1) * SMOKE_SPREAD,
                thunderbolt.posZ + (world.rand.nextDouble() * 2 - 1) * SMOKE_SPREAD,
                0,
                0,
                0);
        }
    }

    public static void spawnImpact(EntityThunderbolt thunderbolt) {
        thunderbolt.worldObj
            .spawnParticle("largeexplode", thunderbolt.posX, thunderbolt.posY, thunderbolt.posZ, 0, 0, 0);
    }

    private ThunderboltEffects() {}
}
