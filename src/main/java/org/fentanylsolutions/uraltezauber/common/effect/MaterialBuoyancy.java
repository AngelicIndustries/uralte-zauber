package org.fentanylsolutions.uraltezauber.common.effect;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.uraltezauber.common.statue.FrozenEntityState;

/** Material density in water, shared by ordinary and possessed movement. Never supplies flight in air. */
public final class MaterialBuoyancy {

    public static boolean touchingWater(EntityLivingBase entity) {
        return entity.worldObj.isMaterialInBB(entity.boundingBox.expand(.05, .02, .05), Material.water);
    }

    /** Samples the actual fluid surface, including flowing-water heights. No block-cell on/off threshold. */
    public static double waterline(EntityLivingBase entity) {
        AxisAlignedBB box = entity.boundingBox;
        double surface = Double.NEGATIVE_INFINITY;
        int bottom = Math.max(0, MathHelper.floor_double(box.minY - .1));
        int top = Math.min(entity.worldObj.getHeight() - 1, MathHelper.floor_double(box.maxY));
        // Fixed horizontal sampling cost, even for unusually large modded mobs.
        int previousX = Integer.MIN_VALUE;
        for (int sx = 0; sx < 3; sx++) {
            int x = MathHelper.floor_double(box.minX + (box.maxX - box.minX) * (sx + .5) / 3);
            if (x == previousX) continue;
            previousX = x;
            int previousZ = Integer.MIN_VALUE;
            for (int sz = 0; sz < 3; sz++) {
                int z = MathHelper.floor_double(box.minZ + (box.maxZ - box.minZ) * (sz + .5) / 3);
                if (z == previousZ) continue;
                previousZ = z;
                for (int y = top; y >= bottom; y--) {
                    Block block = entity.worldObj.getBlock(x, y, z);
                    if (block.getMaterial() != Material.water) continue;
                    boolean covered = entity.worldObj.getBlock(x, y + 1, z)
                        .getMaterial() == Material.water;
                    double height = covered || !(block instanceof BlockLiquid) ? 1
                        : 1 - BlockLiquid.getLiquidHeightPercent(entity.worldObj.getBlockMetadata(x, y, z));
                    if (y + height >= box.minY - .1) surface = Math.max(surface, y + height);
                    break;
                }
            }
        }
        return surface;
    }

    /** Slows continuously to zero at the waterline instead of overshooting and hopping. */
    public static double floatingVelocity(double waterlineError) {
        return Math.max(-.075, Math.min(.075, waterlineError * .12));
    }

    public static double movement(EntityLivingBase entity, double vertical) {
        boolean heavy = ModPotions.ironflesh != null && entity.isPotionActive(ModPotions.ironflesh);
        boolean light = ModPotions.oakflesh != null && entity.isPotionActive(ModPotions.oakflesh);
        if ((!heavy && !light) || entity.worldObj == null
            || FrozenEntityState.isFrozen(entity)
            || entity instanceof EntityPlayer player && player.capabilities.isFlying) return vertical;
        if (heavy && touchingWater(entity)) return Math.min(vertical, -.06);
        if (light && !heavy) {
            double surface = waterline(entity);
            if (Double.isFinite(surface)) {
                // Leave genuine jumps out of shallow water alone; swimming/AI jump pulses stay smooth.
                if (entity.onGround && vertical > .2) return vertical;
                return floatingVelocity(surface - (entity.boundingBox.minY + entity.height * .65));
            }
        }
        return vertical;
    }

    private MaterialBuoyancy() {}
}
