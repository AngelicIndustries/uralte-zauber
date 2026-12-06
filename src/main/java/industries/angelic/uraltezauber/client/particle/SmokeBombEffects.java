package industries.angelic.uraltezauber.client.particle;

import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntitySpellParticleFX;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraftforge.client.event.TextureStitchEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.UralteZauber;

@SideOnly(Side.CLIENT)
public final class SmokeBombEffects {

    public static final SmokeBombEffects INSTANCE = new SmokeBombEffects();

    private static final int CLOUD_VARIANTS = 4;
    private static final IIcon[] CLOUD_TEXTURES = new IIcon[CLOUD_VARIANTS];

    @SubscribeEvent
    public void onTextureStitch(TextureStitchEvent.Pre event) {
        if (event.map.getTextureType() != 0) {
            return;
        }
        for (int index = 0; index < CLOUD_VARIANTS; index++) {
            CLOUD_TEXTURES[index] = event.map.registerIcon(UralteZauber.MODID + ":particle/cloud_" + index);
        }
    }

    public static void spawn(double x, double y, double z, float blastMultiplier) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.theWorld;
        if (world == null || CLOUD_TEXTURES[0] == null) {
            return;
        }

        minecraft.effectRenderer.addEffect(EntityMagicFlashFX.unlit(world, x, y, z, 0, 0, 0, 0, 0, 0));
        LargeExplosionEffects.spawn(world, x, y, z);
        int count = (int) Math.ceil(60 * blastMultiplier);
        double spread = 2 * blastMultiplier;
        minecraft.effectRenderer.addEffect(new EntitySmokeCloudFX(world, x, y, z, CLOUD_TEXTURES, count, spread));
        for (int index = 0; index < count; index++) {
            double[] magicPosition = randomPointInSphere(world.rand, x, y, z, spread);
            float magicBrightness = world.rand.nextFloat() * 0.3F;
            EntitySpellParticleFX magic = new EntitySpellParticleFX(
                world,
                magicPosition[0],
                magicPosition[1],
                magicPosition[2],
                0,
                0,
                0);
            magic.setRBGColorF(magicBrightness, magicBrightness, magicBrightness);
            minecraft.effectRenderer.addEffect(magic);
        }
    }

    static IIcon randomCloudIcon(World world) {
        return CLOUD_TEXTURES[0] == null ? null : CLOUD_TEXTURES[world.rand.nextInt(CLOUD_VARIANTS)];
    }

    public static void stormcloud(industries.angelic.uraltezauber.common.entity.EntityStormcloud cloud) {
        if (cloud.ticksExisted % 2 != 0 || CLOUD_TEXTURES[0] == null) return;
        int count = Math.min(128, Math.max(1, (int) Math.ceil(4 * cloud.getRadius() * cloud.getRadius() / 9)));
        Minecraft.getMinecraft().effectRenderer.addEffect(
            new EntitySmokeCloudFX(
                cloud.worldObj,
                cloud.posX,
                cloud.posY,
                cloud.posZ,
                CLOUD_TEXTURES,
                count,
                cloud.getRadius(),
                false,
                true,
                cloud));
    }

    private static double[] randomPointInSphere(Random random, double x, double y, double z, double radius) {
        if (radius <= 0) {
            return new double[] { x, y, z };
        }
        double offsetX;
        double offsetY;
        double offsetZ;
        do {
            offsetX = random.nextDouble() * 2 - 1;
            offsetY = random.nextDouble() * 2 - 1;
            offsetZ = random.nextDouble() * 2 - 1;
        } while (offsetX * offsetX + offsetY * offsetY + offsetZ * offsetZ > 1);
        return new double[] { x + offsetX * radius, y + offsetY * radius, z + offsetZ * radius };
    }

    private SmokeBombEffects() {}
}
