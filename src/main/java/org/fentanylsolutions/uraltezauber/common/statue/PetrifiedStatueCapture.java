package org.fentanylsolutions.uraltezauber.common.statue;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLiving;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.common.block.ModBlocks;
import org.fentanylsolutions.uraltezauber.common.protection.SpellBlockPlacement;
import org.fentanylsolutions.uraltezauber.common.spell.PetrifyStats;
import org.fentanylsolutions.uraltezauber.common.tile.TileEntityPetrifiedStatue;

/** Adds an invisible breakable stone shell while preserving the original living entity in stasis. */
public final class PetrifiedStatueCapture {

    public static boolean capture(EntityLiving target, SpellCastOrigin origin, int minimumDurationTicks) {
        if (target == null || origin == null || !PetrifyStats.isSupported(minimumDurationTicks)) {
            return false;
        }
        World world = target.worldObj;
        if (world == null || world != origin.getWorld()
            || world.isRemote
            || target.isDead
            || target.deathTime > 0
            || target.getHealth() <= 0
            || FrozenEntityState.isFrozen(target)) {
            return false;
        }

        int rootX = MathHelper.floor_double(target.posX);
        int rootY = MathHelper.floor_double(target.posY);
        int rootZ = MathHelper.floor_double(target.posZ);
        FrozenEntityDiagnostics.logState("SERVER_PETRIFY_CAPTURE", target, FrozenEntityState.Snapshot.THAWED);
        int parts = partCount(target.height, target.isChild());
        if (!hasReplaceableColumn(world, rootX, rootY, rootZ, parts)) {
            return false;
        }

        StatuePose pose = StatuePose.capture(target);

        BlockSnapshot[] snapshots = new BlockSnapshot[parts];
        int placed = 0;
        for (int part = 0; part < parts; part++) {
            int y = rootY + part;
            snapshots[part] = BlockSnapshot.getBlockSnapshot(world, rootX, y, rootZ);
            if (!SpellBlockPlacement
                .place(origin, rootX, y, rootZ, ForgeDirection.UP.ordinal(), ModBlocks.PETRIFIED_STONE, 0)) {
                restoreSnapshots(snapshots, placed);
                return false;
            }
            placed++;
        }

        TileEntityPetrifiedStatue[] tiles = new TileEntityPetrifiedStatue[parts];
        for (int part = 0; part < parts; part++) {
            TileEntity tile = world.getTileEntity(rootX, rootY + part, rootZ);
            if (!(tile instanceof TileEntityPetrifiedStatue statue)) {
                restoreSnapshots(snapshots, placed);
                return false;
            }
            tiles[part] = statue;
        }

        for (int part = 0; part < parts; part++) {
            tiles[part].initialize(
                target.getUniqueID(),
                pose,
                target.width,
                target.height,
                rootY,
                part,
                parts,
                minimumDurationTicks);
        }

        if (!FrozenEntityState.petrify(target, pose, rootX, rootY, rootZ, parts)) {
            restoreSnapshots(snapshots, placed);
            return false;
        }
        return true;
    }

    static int partCount(float height, boolean child) {
        if (child || !Float.isFinite(height) || height < 1.2F) {
            return 1;
        }
        return height < 2.5F ? 2 : 3;
    }

    private static boolean hasReplaceableColumn(World world, int x, int y, int z, int parts) {
        for (int part = 0; part < parts; part++) {
            int partY = y + part;
            if (partY < 0 || partY >= world.getHeight() || !world.blockExists(x, partY, z)) {
                return false;
            }
            Block block = world.getBlock(x, partY, z);
            if (!block.isReplaceable(world, x, partY, z)) {
                return false;
            }
        }
        return true;
    }

    private static void restoreSnapshots(BlockSnapshot[] snapshots, int count) {
        for (int index = count - 1; index >= 0; index--) {
            snapshots[index].restore(true, false);
        }
    }

    private PetrifiedStatueCapture() {}
}
