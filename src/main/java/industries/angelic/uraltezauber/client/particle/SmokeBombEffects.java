package industries.angelic.uraltezauber.client.particle;

import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntitySpellParticleFX;
import net.minecraft.util.IIcon;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.client.event.TextureStitchEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.common.entity.EntityStormcloud;

@SideOnly(Side.CLIENT)
public final class SmokeBombEffects {

    public static final SmokeBombEffects INSTANCE = new SmokeBombEffects();

    private static final Map<EntityStormcloud, Integer> LAST_STRIKE = new WeakHashMap<>();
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

    public static IIcon cloudIcon(int index) {
        return CLOUD_TEXTURES[Math.floorMod(index, CLOUD_VARIANTS)];
    }

    static IIcon randomCloudIcon(World world) {
        return CLOUD_TEXTURES[0] == null ? null : CLOUD_TEXTURES[world.rand.nextInt(CLOUD_VARIANTS)];
    }

    public static void stormcloud(EntityStormcloud cloud) {
        LAST_STRIKE.putIfAbsent(cloud, -10);
        if (cloud.ticksExisted % 2 != 0 || CLOUD_TEXTURES[0] == null) return;
        int count = Math.min(24, Math.max(1, (int) Math.ceil(4 * cloud.getRadius() / 3)));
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

    // A real bolt starts at the victim's X/Z, one block above the bottom of the cloud.
    static float strike(World world, Vec3 origin) {
        EntityStormcloud nearest = null;
        double best = Double.POSITIVE_INFINITY;
        for (EntityStormcloud cloud : LAST_STRIKE.keySet()) {
            if (cloud.isDead || cloud.worldObj != world || Math.abs(cloud.posY + 1 - origin.yCoord) > .5) continue;
            double dx = cloud.posX - origin.xCoord, dz = cloud.posZ - origin.zCoord;
            double distance = dx * dx + dz * dz;
            double reach = cloud.getRadius() + .5;
            if (distance < best && distance <= reach * reach) {
                best = distance;
                nearest = cloud;
            }
        }
        if (nearest == null) return 1;
        LAST_STRIKE.put(nearest, nearest.ticksExisted);
        return (float) Math.min(3, Math.max(1, nearest.getRadius() / 3));
    }

    static float illumination(EntityStormcloud cloud, float partial) {
        float age = cloud.ticksExisted - LAST_STRIKE.getOrDefault(cloud, -10) + partial;
        return Math.max(0, 1 - age / 5);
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
