package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.client.render.ProjectileScale;
import industries.angelic.uraltezauber.common.entity.EntityHomingSpark;

/** Short-lived afterimages trace the turns of a seeking spark. */
@SideOnly(Side.CLIENT)
public final class HomingSparkEffects {

    private static final int IMPACT_SPARKS = 8;

    public static void spawnTrail(EntityHomingSpark spark) {
        float scale = ProjectileScale.visible(spark);
        if (scale <= 1 || MagicMissileEffects.sparkleIcons()[0] == null) return;
        for (int i = 0; i < Math.round((scale - 1) * 2); i++) {
            double t = .5 * i / (scale - 1);
            Minecraft.getMinecraft().effectRenderer.addEffect(
                new EntityMagicSparkleFX(
                    spark.worldObj,
                    spark.posX - t * spark.motionX,
                    spark.posY - t * spark.motionY,
                    spark.posZ - t * spark.motionZ,
                    0,
                    0,
                    0,
                    5,
                    MagicMissileEffects.sparkleIcons(),
                    .8F,
                    1,
                    1,
                    .1F,
                    .4F,
                    1).scale(scale * .7F));
        }
    }

    public static void spawnImpact(EntityHomingSpark spark) {
        World world = spark.worldObj;
        IIcon[] firstAnimation = MagicMissileEffects.lightningIcons();
        if (world == null || firstAnimation[0] == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        int sparks = Math.round(IMPACT_SPARKS * ProjectileScale.visible(spark));
        for (int index = 0; index < sparks; index++) {
            double x = spark.posX + world.rand.nextDouble() - 0.5;
            double y = spark.posY + spark.height / 2 + world.rand.nextDouble() - 0.5;
            double z = spark.posZ + world.rand.nextDouble() - 0.5;
            IIcon[] animation = index == 0 ? firstAnimation : MagicMissileEffects.randomLightningAnimation(world.rand);
            minecraft.effectRenderer.addEffect(new EntityMagicSparkFX(world, x, y, z, animation));
        }
    }

    private HomingSparkEffects() {}
}
