package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.util.IIcon;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.client.event.TextureStitchEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.UralteZauber;

@SideOnly(Side.CLIENT)
public final class SnareEffects {

    public static final SnareEffects INSTANCE = new SnareEffects();

    private static final IIcon[] LEAF_ICONS = new IIcon[16];
    private static final double PARTICLE_SPACING = 0.85;
    private static final double PARTICLE_JITTER = 0.1;
    private static final int DART_DESPAWN_LEAF_COUNT = 7;

    @SubscribeEvent
    public void onTextureStitch(TextureStitchEvent.Pre event) {
        if (event.map.getTextureType() != 0) {
            return;
        }
        for (int frame = 0; frame < LEAF_ICONS.length; frame++) {
            LEAF_ICONS[frame] = event.map.registerIcon(UralteZauber.MODID + ":particle/leaf_" + frame);
        }
    }

    static void spawn(Vec3 origin, Vec3 direction, double distance, float scale) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.theWorld;
        if (world == null || LEAF_ICONS[0] == null || MagicMissileEffects.sparkleIcons()[0] == null) {
            return;
        }
        for (double position = PARTICLE_SPACING; position <= distance; position += PARTICLE_SPACING / scale) {
            float size = 1 + (scale - 1) * ParticleRay.taper(position);
            double x = origin.xCoord + position * direction.xCoord
                + PARTICLE_JITTER * size * (world.rand.nextDouble() * 2 - 1);
            double y = origin.yCoord + position * direction.yCoord
                + PARTICLE_JITTER * size * (world.rand.nextDouble() * 2 - 1);
            double z = origin.zCoord + position * direction.zCoord
                + PARTICLE_JITTER * size * (world.rand.nextDouble() * 2 - 1);
            float brightness = world.rand.nextFloat() * 0.25F;
            minecraft.effectRenderer.addEffect(
                new EntityMagicSparkleFX(
                    world,
                    x,
                    y,
                    z,
                    0,
                    0,
                    0,
                    20 + world.rand.nextInt(8),
                    MagicMissileEffects.sparkleIcons(),
                    brightness,
                    brightness + 0.1F,
                    0,
                    brightness,
                    brightness + 0.1F,
                    0).scale(size));
            minecraft.effectRenderer
                .addEffect(new EntityMagicLeafFX(world, x, y, z, 40 + world.rand.nextInt(10), LEAF_ICONS).scale(size));
        }
        Vec3 end = origin
            .addVector(direction.xCoord * distance, direction.yCoord * distance, direction.zCoord * distance);
        int leaves = Math.round(10 * (scale - 1));
        for (int i = 0; i < leaves; i++) {
            double angle = i * Math.PI * 2 / leaves;
            double x = Math.cos(angle), z = Math.sin(angle);
            minecraft.effectRenderer.addEffect(
                new EntityDartLeafFX(
                    world,
                    end.xCoord + .34 * x,
                    end.yCoord,
                    end.zCoord + .34 * z,
                    16 + world.rand.nextInt(8),
                    LEAF_ICONS[world.rand.nextInt(LEAF_ICONS.length)],
                    -.02 * z,
                    scale * (.045 + world.rand.nextDouble() * .04),
                    .02 * x,
                    scale,
                    .42F));
        }
    }

    public static void spawnDartLeaf(double x, double y, double z, int lifetime) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.theWorld;
        if (world != null && LEAF_ICONS[0] != null) {
            IIcon icon = LEAF_ICONS[world.rand.nextInt(LEAF_ICONS.length)];
            minecraft.effectRenderer.addEffect(new EntityDartLeafFX(world, x, y, z, lifetime, icon));
        }
    }

    static IIcon[] leafIcons() {
        return LEAF_ICONS;
    }

    public static void spawnDartDespawn(double x, double y, double z, int hitSide) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.theWorld;
        if (world == null || LEAF_ICONS[0] == null) {
            return;
        }

        double normalX = sideX(hitSide);
        double normalY = sideY(hitSide);
        double normalZ = sideZ(hitSide);
        for (int index = 0; index < DART_DESPAWN_LEAF_COUNT; index++) {
            double tangentX = world.rand.nextDouble() * 2 - 1;
            double tangentY = world.rand.nextDouble() * 2 - 1;
            double tangentZ = world.rand.nextDouble() * 2 - 1;
            double normalComponent = tangentX * normalX + tangentY * normalY + tangentZ * normalZ;
            tangentX -= normalComponent * normalX;
            tangentY -= normalComponent * normalY;
            tangentZ -= normalComponent * normalZ;
            double tangentLength = Math.sqrt(tangentX * tangentX + tangentY * tangentY + tangentZ * tangentZ);
            if (tangentLength > 0.0001) {
                tangentX /= tangentLength;
                tangentY /= tangentLength;
                tangentZ /= tangentLength;
            }

            double outwardSpeed = 0.025 + world.rand.nextDouble() * 0.035;
            double tangentSpeed = 0.015 + world.rand.nextDouble() * 0.035;
            double offset = 0.035;
            IIcon icon = LEAF_ICONS[world.rand.nextInt(LEAF_ICONS.length)];
            minecraft.effectRenderer.addEffect(
                new EntityDartLeafFX(
                    world,
                    x + normalX * offset + tangentX * world.rand.nextDouble() * 0.04,
                    y + normalY * offset + tangentY * world.rand.nextDouble() * 0.04,
                    z + normalZ * offset + tangentZ * world.rand.nextDouble() * 0.04,
                    18 + world.rand.nextInt(9),
                    icon,
                    normalX * outwardSpeed + tangentX * tangentSpeed,
                    normalY * outwardSpeed + tangentY * tangentSpeed,
                    normalZ * outwardSpeed + tangentZ * tangentSpeed,
                    0.9F + world.rand.nextFloat() * 0.35F,
                    0.12F));
        }
    }

    private static int sideX(int side) {
        return side == 4 ? -1 : side == 5 ? 1 : 0;
    }

    private static int sideY(int side) {
        return side == 0 ? -1 : side == 1 ? 1 : 0;
    }

    private static int sideZ(int side) {
        return side == 2 ? -1 : side == 3 ? 1 : 0;
    }

    private SnareEffects() {}
}
