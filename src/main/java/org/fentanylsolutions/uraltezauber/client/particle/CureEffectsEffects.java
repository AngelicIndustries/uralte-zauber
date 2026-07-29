package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Official Cure Effects presentation: ten pale blue-white sparkles rising
 * around the caster, with no Heal helix.
 */
@SideOnly(Side.CLIENT)
public final class CureEffectsEffects {

    private static final int SPARKLE_COUNT = 10;
    /*
     * Official uses (0.8, 0.8, 1), which Angelica's full-bright particle path
     * tone-maps to white. This more saturated input preserves the intended pale
     * blue appearance after shader bloom.
     */
    private static final float SPARKLE_RED = 0.3F;
    private static final float SPARKLE_GREEN = 0.6F;
    private static final float SPARKLE_BLUE = 1;

    public static void spawn(EntityLivingBase target) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = target.worldObj;
        if (MagicMissileEffects.sparkleIcons()[0] == null) {
            return;
        }
        for (int index = 0; index < SPARKLE_COUNT; index++) {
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
                    SPARKLE_RED,
                    SPARKLE_GREEN,
                    SPARKLE_BLUE,
                    SPARKLE_RED,
                    SPARKLE_GREEN,
                    SPARKLE_BLUE));
        }
    }

    private CureEffectsEffects() {}
}
