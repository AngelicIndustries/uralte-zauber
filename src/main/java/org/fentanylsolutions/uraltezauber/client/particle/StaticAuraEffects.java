package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Original persistent electric-spark ambience for Static Aura. */
@SideOnly(Side.CLIENT)
public final class StaticAuraEffects {

    public static void spawnAmbient(EntityLivingBase entity) {
        if (MagicMissileEffects.lightningIcons()[0] == null) {
            return;
        }
        World world = entity.worldObj;
        double x = entity.boundingBox.minX
            + world.rand.nextDouble() * (entity.boundingBox.maxX - entity.boundingBox.minX);
        double y = entity.boundingBox.minY
            + world.rand.nextDouble() * (entity.boundingBox.maxY - entity.boundingBox.minY);
        double z = entity.boundingBox.minZ
            + world.rand.nextDouble() * (entity.boundingBox.maxZ - entity.boundingBox.minZ);
        Minecraft.getMinecraft().effectRenderer.addEffect(
            new EntityMagicSparkFX(world, x, y, z, MagicMissileEffects.randomLightningAnimation(world.rand)));
    }

    private StaticAuraEffects() {}
}
