package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityEnchantmentTableParticleFX;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.UralteZauber;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class TransportationEffects {

    private static final String TRAVEL_SOUND = UralteZauber.MODID + ":spell.transportation.travel";
    private static final int PARTICLE_COUNT = 20;

    public static void spawn(int blockX, int blockY, int blockZ, int dismountEntityId) {
        World world = Minecraft.getMinecraft().theWorld;
        if (world == null) {
            return;
        }
        Entity entity = world.getEntityByID(dismountEntityId);
        if (dismountEntityId != -1 && entity != null) {
            entity.mountEntity(null);
        }

        world.playSound(blockX, blockY, blockZ, TRAVEL_SOUND, 1, 1, false);
        for (int index = 0; index < PARTICLE_COUNT; index++) {
            Position position = randomPosition(world, blockX, blockY, blockZ);
            if (MagicMissileEffects.sparkleIcons()[0] != null) {
                Minecraft.getMinecraft().effectRenderer.addEffect(
                    new EntityMagicSparkleFX(
                        world,
                        position.x,
                        position.y,
                        position.z,
                        0,
                        0.02,
                        0,
                        80 + world.rand.nextInt(10),
                        MagicMissileEffects.sparkleIcons(),
                        0.6F,
                        1,
                        0.6F,
                        0.6F,
                        1,
                        0.6F));
            }
        }
        for (int index = 0; index < PARTICLE_COUNT; index++) {
            Position position = randomPosition(world, blockX, blockY, blockZ);
            world.spawnParticle("happyVillager", position.x, position.y, position.z, 0, 0.02, 0);
        }
        for (int index = 0; index < PARTICLE_COUNT; index++) {
            Position position = randomPosition(world, blockX, blockY, blockZ);
            EntityEnchantmentTableParticleFX glyph = new EntityEnchantmentTableParticleFX(
                world,
                position.x,
                position.y,
                position.z,
                0,
                0.02,
                0);
            glyph.setRBGColorF(1, 1, 1);
            Minecraft.getMinecraft().effectRenderer.addEffect(glyph);
        }
    }

    private static Position randomPosition(World world, int blockX, int blockY, int blockZ) {
        double angle = world.rand.nextFloat() * Math.PI * 2;
        return new Position(
            blockX + 0.5 + Math.cos(angle),
            blockY + world.rand.nextDouble() * 2,
            blockZ + 0.5 + Math.sin(angle));
    }

    private static final class Position {

        private final double x;
        private final double y;
        private final double z;

        private Position(double x, double y, double z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    private TransportationEffects() {}
}
