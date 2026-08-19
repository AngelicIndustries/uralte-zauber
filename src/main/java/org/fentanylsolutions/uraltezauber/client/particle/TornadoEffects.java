package org.fentanylsolutions.uraltezauber.client.particle;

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

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.entity.EntityTornado;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Exact terrain-fragment funnel and moving wind audio for Tornado. */
@SideOnly(Side.CLIENT)
public final class TornadoEffects {

    private static final ResourceLocation AMBIENT_SOUND = new ResourceLocation(
        UralteZauber.MODID,
        "entity.tornado.ambient");
    private static final int PARTICLE_ITERATIONS = 9;
    private static final int TERRAIN_PARTICLES_PER_ITERATION = 2;
    private static final int TERRAIN_PARTICLE_LIFETIME = 100;
    private static final int AMBIENT_SOUND_INTERVAL = 120;

    public static void spawn(EntityTornado tornado) {
        World world = tornado.worldObj;
        if (tornado.ticksExisted % AMBIENT_SOUND_INTERVAL == 1) {
            Minecraft.getMinecraft()
                .getSoundHandler()
                .playSound(new TornadoSound(tornado));
        }

        for (int iteration = 0; iteration < PARTICLE_ITERATIONS; iteration++) {
            double yOffset = world.rand.nextDouble() * EntityTornado.HEIGHT;
            int blockX = (int) tornado.posX - 2 + world.rand.nextInt(4);
            int blockZ = (int) tornado.posZ - 2 + world.rand.nextInt(4);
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

            double radius = yOffset / 3 + 0.5;
            for (int particle = 0; particle < TERRAIN_PARTICLES_PER_ITERATION; particle++) {
                Minecraft.getMinecraft().effectRenderer.addEffect(
                    new EntityTornadoFX(
                        world,
                        TERRAIN_PARTICLE_LIFETIME,
                        tornado.posX,
                        tornado.posZ,
                        radius,
                        tornado.posY + yOffset,
                        tornado.getHorizontalVelocityX(),
                        tornado.getHorizontalVelocityZ(),
                        block,
                        metadata,
                        blockX,
                        blockY,
                        blockZ));
            }

            if (world.rand.nextInt(3) == 0) {
                spawnSurfaceParticle(tornado, block);
            }
        }
    }

    private static void spawnSurfaceParticle(EntityTornado tornado, Block block) {
        World world = tornado.worldObj;
        Material material = block.getMaterial();
        if (material != Material.leaves && material != Material.snow && material != Material.craftedSnow) {
            return;
        }
        double yOffset = world.rand.nextDouble() * EntityTornado.HEIGHT;
        double radius = yOffset / 3 + 0.5;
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
