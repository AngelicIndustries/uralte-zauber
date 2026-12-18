package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.client.entity.EntityHealBuffFX;
import industries.angelic.uraltezauber.client.render.SpellColours;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Dark sparkles, a deep shade of the spell's colour, and a buff ring in its colour. */
@SideOnly(Side.CLIENT)
public final class MetamorphosisEffects {

    private static final int DARK_MAGIC_PARTICLES = 20;

    public static void spawn(World world, EntityLivingBase target, double x, double y, double z) {
        Minecraft minecraft = Minecraft.getMinecraft();
        float[] colour = SpellColours.colour(SpellIds.METAMORPHOSIS);
        int buffColour = SpellColours.rgb(SpellIds.METAMORPHOSIS);
        double width = target == null ? 0.8 : Math.max(0.8, target.width);
        double height = target == null ? 1.8 : Math.max(0.8, target.height);
        double baseY = target == null ? y : target.boundingBox.minY;
        double centerX = target == null ? x : target.posX;
        double centerZ = target == null ? z : target.posZ;
        if (MagicMissileEffects.sparkleIcons()[0] != null) {
            for (int index = 0; index < DARK_MAGIC_PARTICLES; index++) {
                double particleX = centerX + (world.rand.nextDouble() - 0.5) * width;
                double particleY = baseY + world.rand.nextDouble() * height;
                double particleZ = centerZ + (world.rand.nextDouble() - 0.5) * width;
                minecraft.effectRenderer.addEffect(
                    new EntityMagicSparkleFX(
                        world,
                        particleX,
                        particleY,
                        particleZ,
                        (world.rand.nextDouble() - 0.5) * 0.015,
                        world.rand.nextDouble() * 0.015,
                        (world.rand.nextDouble() - 0.5) * 0.015,
                        16 + world.rand.nextInt(8),
                        MagicMissileEffects.sparkleIcons(),
                        colour[0] * 0.15F,
                        colour[1] * 0.15F,
                        colour[2] * 0.15F,
                        colour[0] * 0.03F,
                        colour[1] * 0.03F,
                        colour[2] * 0.03F).scale(0.55F));
            }
        }
        world.spawnEntityInWorld(
            target == null ? new EntityHealBuffFX(world, x, y, z, buffColour)
                : new EntityHealBuffFX(world, target, buffColour));
    }

    private MetamorphosisEffects() {}
}
