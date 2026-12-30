package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.client.entity.EntityHealBuffFX;
import industries.angelic.uraltezauber.common.spell.SpellIds;

@SideOnly(Side.CLIENT)
public final class HealEffects {

    private static final int SPARKLE_COUNT = 10;
    private static final int MAX_SPARKLE_COUNT = 40;
    private static final double REFERENCE_WIDTH = 0.6;
    private static final double REFERENCE_HEIGHT = 1.8;

    public static void spawn(EntityLivingBase target, ResourceLocation spell, float scale) {
        boolean greater = SpellIds.GREATER_HEAL.equals(spell);
        boolean group = SpellIds.GROUP_HEAL.equals(spell);
        float power = (scale - 1) * .5F;
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = target.worldObj;
        if (MagicMissileEffects.sparkleIcons()[0] != null) {
            double width = Math.max(target.boundingBox.maxX - target.boundingBox.minX, target.width);
            double height = Math.max(target.boundingBox.maxY - target.boundingBox.minY, target.height);
            double horizontalSpread = Math.max(1, width * 0.65);
            double sizeRatio = Math.max(width / REFERENCE_WIDTH, height / REFERENCE_HEIGHT);
            double boundsBlend = Math.min(1, Math.max(0, (sizeRatio - 1) / 2));
            int sparkleCount = Math.min(
                MAX_SPARKLE_COUNT,
                (int) Math.ceil(
                    SPARKLE_COUNT * Math.cbrt(
                        Math.max(1, width / REFERENCE_WIDTH) * Math.max(1, width / REFERENCE_WIDTH)
                            * Math.max(1, height / REFERENCE_HEIGHT))));
            // Fold the loose sparks into rising strands. Keep each member of a group light.
            boolean firstPerson = target == minecraft.renderViewEntity && minecraft.gameSettings.thirdPersonView == 0;
            float starSize = firstPerson ? .3F : 1;
            int strands = greater ? 2 : 1;
            int count = Math.round(power * (group ? 12 : 24));
            double radius = Math.min(4, Math.max(.6, width * .65)) * (1 + .6 * power);
            double phase = world.rand.nextDouble() * 2 * Math.PI;
            for (int i = 0; i < count; i++) {
                double t = (double) i / count;
                for (int side = 0; side < strands; side++) {
                    double angle = phase + t * 2 * Math.PI + side * Math.PI;
                    double x = Math.cos(angle), z = Math.sin(angle);
                    double r = radius * (1 - .45 * t);
                    double y = target.boundingBox.minY + height * t;
                    minecraft.effectRenderer.addEffect(
                        new EntityMagicSparkleFX(
                            world,
                            target.posX + x * r,
                            y,
                            target.posZ + z * r,
                            -.025 * (x + z),
                            .04 + .04 * t,
                            .025 * (x - z),
                            14 + (int) (10 * t),
                            MagicMissileEffects.sparkleIcons(),
                            1,
                            .83F,
                            .22F,
                            1,
                            1,
                            .85F).scale(starSize * (1 + power)));
                }
            }
            for (int index = 0; index < sparkleCount; index++) {
                double x = target.posX + (world.rand.nextDouble() * 2 - 1) * horizontalSpread;
                double upstreamY = target.boundingBox.minY + target.getEyeHeight() - 0.5 + world.rand.nextDouble();
                double boundsY = target.boundingBox.minY + world.rand.nextDouble() * height;
                double y = upstreamY + (boundsY - upstreamY) * boundsBlend;
                double z = target.posZ + (world.rand.nextDouble() * 2 - 1) * horizontalSpread;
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
                        1,
                        1,
                        0.3F,
                        1,
                        1,
                        0.3F).scale(starSize));
            }
        }
        world.spawnEntityInWorld(new EntityHealBuffFX(world, target, greater ? 0xffff4d : -1, 1 + .6F * power));
    }

    private HealEffects() {}
}
