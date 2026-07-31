package org.fentanylsolutions.uraltezauber.common.protection;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.ForgeEventFactory;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

/**
 * Central permission and rollback path for blocks placed by player spells.
 */
public final class SpellBlockPlacement {

    public static boolean place(EntityLivingBase caster, World world, int x, int y, int z, int side, Block block,
        int metadata) {
        if (caster == null) {
            return false;
        }
        return placeChecked(caster, OwnerIdentity.of(caster), world, x, y, z, side, block, metadata);
    }

    public static boolean place(SpellCastOrigin origin, int x, int y, int z, int side, Block block, int metadata) {
        if (origin == null) {
            return false;
        }
        return placeChecked(origin.getCaster(), origin.getOwner(), origin.getWorld(), x, y, z, side, block, metadata);
    }

    public static boolean place(EntityLivingBase caster, OwnerIdentity owner, World world, int x, int y, int z,
        int side, Block block, int metadata) {
        return placeChecked(caster, owner, world, x, y, z, side, block, metadata);
    }

    private static boolean placeChecked(EntityLivingBase caster, OwnerIdentity owner, World world, int x, int y, int z,
        int side, Block block, int metadata) {
        if (owner == null || world == null
            || world.isRemote
            || block == null
            || !GameplayConfig.playerBlockDamage
            || y < 0
            || y >= world.getHeight()
            || !world.blockExists(x, y, z)
            || !SpellProtections.canEditBlock(owner, world, x, y, z)) {
            return false;
        }

        EntityPlayer player = caster instanceof EntityPlayer ? (EntityPlayer) caster : null;
        if (player != null) {
            ItemStack heldItem = player.getHeldItem();
            if (!player.capabilities.allowEdit || !world.canMineBlock(player, x, y, z)
                || !player.canPlayerEdit(x, y, z, side, heldItem)) {
                return false;
            }
        }

        BlockSnapshot snapshot = BlockSnapshot.getBlockSnapshot(world, x, y, z);
        if (!world.setBlock(x, y, z, block, metadata, 3)) {
            return false;
        }
        if (player != null
            && ForgeEventFactory.onPlayerBlockPlace(player, snapshot, ForgeDirection.getOrientation(side))
                .isCanceled()) {
            snapshot.restore(true, false);
            return false;
        }
        return true;
    }

    private SpellBlockPlacement() {}
}
