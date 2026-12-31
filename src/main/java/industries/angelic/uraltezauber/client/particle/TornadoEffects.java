package industries.angelic.uraltezauber.client.particle;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.init.Blocks;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.common.entity.EntityTornado;

/** Terrain-fragment funnel and moving wind audio for Tornado. */
@SideOnly(Side.CLIENT)
public final class TornadoEffects {

    private static final ResourceLocation AMBIENT_SOUND = new ResourceLocation(
        UralteZauber.MODID,
        "entity.tornado.ambient");
    private static final int AMBIENT_SOUND_INTERVAL = 120;

    public static void spawn(EntityTornado tornado) {
        World world = tornado.worldObj;
        if (tornado.ticksExisted % AMBIENT_SOUND_INTERVAL == 1) {
            Minecraft.getMinecraft()
                .getSoundHandler()
                .playSound(new TornadoSound(tornado));
        }

        double widen = width(tornado.getPullRadius());
        double reach = Math.min(12, tornado.getPullRadius());
        // The wind carries the silhouette. Sample a few pieces of the actual floor, from inside its reach.
        int pieces = Math.max(1, (int) (4 + 2 * widen) >> Minecraft.getMinecraft().gameSettings.particleSetting);
        for (int i = 0; i < pieces; i++) {
            double a = world.rand.nextDouble() * Math.PI * 2;
            double distance = Math.sqrt(world.rand.nextDouble()) * reach;
            int blockX = MathHelper.floor_double(tornado.posX + distance * Math.cos(a));
            int blockZ = MathHelper.floor_double(tornado.posZ + distance * Math.sin(a));
            Integer surfaceY = EntityTornado
                .nearestSurfaceY(world, blockX, MathHelper.floor_double(tornado.posY + 3), blockZ, 5);
            if (surfaceY == null) {
                continue;
            }

            int blockY = surfaceY - 1;
            Block block = world.getBlock(blockX, blockY, blockZ);
            int metadata = world.getBlockMetadata(blockX, blockY, blockZ);
            if (!canPickUp(block)) {
                BiomeGenBase biome = world.getBiomeGenForCoords(blockX, blockZ);
                block = biome == null || biome.topBlock == null ? Blocks.grass : biome.topBlock;
                metadata = biome == null ? 0 : biome.field_150604_aj;
            }

            Minecraft.getMinecraft().effectRenderer
                .addEffect(new EntityTornadoFX(tornado, widen, block, metadata, blockX, blockY, blockZ));

            if (world.rand.nextInt(3) == 0) {
                spawnSurfaceParticle(tornado, block, widen);
            }
        }
    }

    public static double width(double pullRadius) {
        return Math.max(.25, Math.min(6, pullRadius / 2));
    }

    public static double height(double width) {
        return EntityTornado.HEIGHT * (1 + .35 * Math.min(1.5, width - 1));
    }

    public static double funnel(double progress) {
        return .48 + progress * (1.1 + 1.7 * progress);
    }

    private static void spawnSurfaceParticle(EntityTornado tornado, Block block, double widen) {
        World world = tornado.worldObj;
        Material material = block.getMaterial();
        if (material != Material.leaves && material != Material.snow && material != Material.craftedSnow) {
            return;
        }
        double progress = world.rand.nextDouble();
        double yOffset = progress * height(widen);
        double radius = funnel(progress) * widen;
        double x = tornado.posX + (world.rand.nextDouble() * 2 - 1) * radius;
        double y = tornado.posY + yOffset;
        double z = tornado.posZ + (world.rand.nextDouble() * 2 - 1) * radius;
        int lifetime = 40 + world.rand.nextInt(10);
        if (material == Material.leaves) {
            IIcon[] icons = SnareEffects.leafIcons();
            if (icons[0] != null) {
                EntityDartLeafFX leaf = new EntityDartLeafFX(
                    world,
                    x,
                    y,
                    z,
                    lifetime,
                    icons[world.rand.nextInt(icons.length)]);
                leaf.noClip = false;
                Minecraft.getMinecraft().effectRenderer.addEffect(leaf);
            }
        } else {
            IIcon icon = FrostRayEffects.randomSnowIcon(world);
            if (icon != null) {
                Minecraft.getMinecraft().effectRenderer
                    .addEffect(new EntityMagicSnowFX(world, x, y, z, 0, -0.02, 0, lifetime, icon));
            }
        }
    }

    private static boolean canPickUp(Block block) {
        Material material = block.getMaterial();
        return material == Material.craftedSnow || material == Material.ground
            || material == Material.grass
            || material == Material.lava
            || material == Material.sand
            || material == Material.snow
            || material == Material.water
            || material == Material.plants
            || material == Material.leaves
            || material == Material.vine;
    }

    private static final class TornadoSound extends MovingSound {

        private final EntityTornado tornado;

        private TornadoSound(EntityTornado tornado) {
            super(AMBIENT_SOUND);
            this.tornado = tornado;
            volume = 1;
            field_147663_c = 1;
            repeat = false;
            update();
        }

        @Override
        public void update() {
            xPosF = (float) tornado.posX;
            yPosF = (float) tornado.posY;
            zPosF = (float) tornado.posZ;
            if (tornado.isDead) {
                donePlaying = true;
            }
        }
    }

    private TornadoEffects() {}
}
