package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.client.render.ProjectileScale;
import industries.angelic.uraltezauber.common.entity.EntityLightningDisc;

/** Original eight-spark-per-tick particle plane surrounding Lightning Disc. */
@SideOnly(Side.CLIENT)
public final class LightningDiscEffects {

    public static void spawnTrail(EntityLightningDisc disc) {
        if (MagicMissileEffects.lightningIcons()[0] == null) {
            return;
        }
        float size = ProjectileScale.of(disc);
        for (int index = 0; index < 8 * size; index++) {
            double x = disc.posX + (disc.worldObj.rand.nextFloat() * 2 - 1) * size;
            double z = disc.posZ + (disc.worldObj.rand.nextFloat() * 2 - 1) * size;
            Minecraft.getMinecraft().effectRenderer.addEffect(
                new EntityMagicSparkFX(
                    disc.worldObj,
                    x,
                    disc.posY,
                    z,
                    MagicMissileEffects.randomLightningAnimation(disc.worldObj.rand)));
        }
    }

    private LightningDiscEffects() {}
}
