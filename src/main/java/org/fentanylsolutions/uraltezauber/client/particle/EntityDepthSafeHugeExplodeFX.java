package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Vanilla huge-explosion emitter using depth-safe large explosion children. */
@SideOnly(Side.CLIENT)
final class EntityDepthSafeHugeExplodeFX extends EntityFX {

    private static final int LIFETIME = 8;
    private static final int EXPLOSIONS_PER_TICK = 6;
    private static final double SPREAD = 4;
    private int age;

    EntityDepthSafeHugeExplodeFX(World world, double x, double y, double z) {
        super(world, x, y, z, 0, 0, 0);
    }

    @Override
    public void renderParticle(Tessellator tessellator, float partialTicks, float rotationX, float rotationZ,
        float rotationYZ, float rotationXY, float rotationXZ) {}

    @Override
    public void onUpdate() {
        Minecraft minecraft = Minecraft.getMinecraft();
        for (int index = 0; index < EXPLOSIONS_PER_TICK; index++) {
            double x = posX + (rand.nextDouble() - rand.nextDouble()) * SPREAD;
            double y = posY + (rand.nextDouble() - rand.nextDouble()) * SPREAD;
            double z = posZ + (rand.nextDouble() - rand.nextDouble()) * SPREAD;
            minecraft.effectRenderer.addEffect(
                new EntityDepthSafeLargeExplodeFX(
                    minecraft.getTextureManager(),
                    worldObj,
                    x,
                    y,
                    z,
                    (double) age / LIFETIME,
                    false));
        }
        age++;
        if (age == LIFETIME) {
            setDead();
        }
    }

    @Override
    public int getFXLayer() {
        return 1;
    }
}
