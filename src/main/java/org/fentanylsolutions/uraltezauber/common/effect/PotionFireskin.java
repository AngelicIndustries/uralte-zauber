package org.fentanylsolutions.uraltezauber.common.effect;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import org.fentanylsolutions.uraltezauber.common.block.ModBlocks;
import org.fentanylsolutions.uraltezauber.common.protection.SpellProtections;

/** The persistent extinguishing, flame-particle, and contact-smelting portion of Fireskin. */
public final class PotionFireskin extends PotionMagicEffect {

    public PotionFireskin(int id) {
        super(id, false, 0xff2f02, "potion.uraltezauber.fireskin", "textures/gui/potion_icons/fireskin.png");
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
    }

    @Override
    public void performEffect(EntityLivingBase entity, int amplifier) {
        entity.extinguish();
        World world = entity.worldObj;
        if (world.isRemote) {
            double x = entity.posX + (world.rand.nextDouble() - 0.5) * entity.width;
            double y = ambientParticleY(entity, world.rand.nextDouble());
            double z = entity.posZ + (world.rand.nextDouble() - 0.5) * entity.width;
            world.spawnParticle("flame", x, y, z, 0, 0, 0);
            return;
        }
        smeltTouchingBlocks(entity);
    }

    static int smeltTouchingBlocks(EntityLivingBase entity) {
        World world = entity.worldObj;
        int minX = MathHelper.floor_double(entity.boundingBox.minX - 0.1);
        int minY = MathHelper.floor_double(entity.boundingBox.minY - 0.1);
        int minZ = MathHelper.floor_double(entity.boundingBox.minZ - 0.1);
        int maxX = MathHelper.floor_double(entity.boundingBox.maxX + 0.1);
        int maxY = MathHelper.floor_double(entity.boundingBox.maxY + 0.1);
        int maxZ = MathHelper.floor_double(entity.boundingBox.maxZ + 0.1);
        int removed = 0;
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    Block block = world.getBlock(x, y, z);
                    if (!isSmeltableOnContact(block) || !SpellProtections.canEditBlock(entity, world, x, y, z)
                        || !smeltBlock(world, x, y, z, block)) {
                        continue;
                    }
                    removed++;
                    if (world instanceof WorldServer server && world.rand.nextFloat() < 0.7F) {
                        server.func_147487_a("flame", x + 0.5, y + 0.5, z + 0.5, 3, 0.05, 0.05, 0.05, 0.01);
                    }
                }
            }
        }
        if (removed > 0) {
            world.playSoundEffect(
                entity.posX,
                entity.posY,
                entity.posZ,
                "random.fizz",
                0.6F,
                0.8F + world.rand.nextFloat() * 0.4F);
        }
        return removed;
    }

    static boolean isSmeltableOnContact(Block block) {
        return block == Blocks.web || block == ModBlocks.VANISHING_COBWEB
            || block == Blocks.snow_layer
            || block == Blocks.snow
            || block == Blocks.ice;
    }

    private static boolean smeltBlock(World world, int x, int y, int z, Block block) {
        if (block != Blocks.ice || world.provider.isHellWorld) {
            return world.setBlockToAir(x, y, z);
        }
        return world.setBlock(x, y, z, Blocks.water);
    }

    static double ambientParticleY(EntityLivingBase entity, double heightFraction) {
        double height = Math.max(entity.boundingBox.maxY - entity.boundingBox.minY, entity.height);
        return entity.boundingBox.minY + heightFraction * height;
    }
}
