package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class MinionEffects {

    public static void spawnAmbient(EntityLivingBase minion) {
        if (MagicMissileEffects.sparkleIcons()[0] == null) {
            return;
        }
        World world = minion.worldObj;
        Minecraft.getMinecraft().effectRenderer.addEffect(
            new EntityMagicSparkleFX(
                world,
                minion.posX + world.rand.nextFloat() - 0.5,
                minion.boundingBox.minY + world.rand.nextFloat() * minion.height,
                minion.posZ + world.rand.nextFloat() - 0.5,
                0,
                0.01,
                0,
                16 + world.rand.nextInt(8),
                MagicMissileEffects.sparkleIcons(),
                0.1F,
                0,
                0,
                0.02F,
                0,
                0).scale(0.45F));
    }

    private MinionEffects() {}
}
