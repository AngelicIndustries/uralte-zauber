package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.client.render.ProjectileScale;
import industries.angelic.uraltezauber.common.entity.EntityThunderbolt;

@SideOnly(Side.CLIENT)
public final class ThunderboltEffects {

    private static final double SMOKE_SPREAD = 0.1;

    public static void spawnTrail(EntityThunderbolt thunderbolt) {
        World world = thunderbolt.worldObj;
        float scale = ProjectileScale.visible(thunderbolt);
        IIcon[] animation = MagicMissileEffects.randomLightningAnimation(world.rand);
        if (animation[0] != null) {
            Minecraft.getMinecraft().effectRenderer.addEffect(
                new EntityMagicSparkFX(
                    world,
                    thunderbolt.posX,
                    thunderbolt.posY + thunderbolt.height / 2,
                    thunderbolt.posZ,
                    animation).scale(scale));
            for (int i = 1; i <= Math.round((scale - 1) * 2); i++) {
                double t = i / (1 + (scale - 1) * 2);
                Minecraft.getMinecraft().effectRenderer.addEffect(
                    new EntityMagicSparkFX(
                        world,
                        thunderbolt.posX - thunderbolt.motionX * t,
                        thunderbolt.posY + thunderbolt.height / 2 - thunderbolt.motionY * t,
                        thunderbolt.posZ - thunderbolt.motionZ * t,
                        MagicMissileEffects.randomLightningAnimation(world.rand)).scale(scale * (float) (1 - .6 * t)));
            }
        }
        for (int index = 0; index < 4; index++) {
            world.spawnParticle(
                "smoke",
                thunderbolt.posX + (world.rand.nextDouble() * 2 - 1) * SMOKE_SPREAD * scale,
                thunderbolt.posY + thunderbolt.height / 2 + (world.rand.nextDouble() * 2 - 1) * SMOKE_SPREAD * scale,
                thunderbolt.posZ + (world.rand.nextDouble() * 2 - 1) * SMOKE_SPREAD * scale,
                0,
                0,
                0);
        }
    }

    public static void spawnImpact(EntityThunderbolt thunderbolt) {
        LargeExplosionEffects.spawn(thunderbolt.worldObj, thunderbolt.posX, thunderbolt.posY, thunderbolt.posZ);
    }

    private ThunderboltEffects() {}
}
