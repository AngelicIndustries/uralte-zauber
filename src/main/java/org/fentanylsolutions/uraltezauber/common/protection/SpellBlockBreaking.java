package org.fentanylsolutions.uraltezauber.common.protection;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.BlockEvent;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;

/** One block-edit gate shared by terrain spells; callers revalidate state after external hooks. */
public final class SpellBlockBreaking {

    public static boolean canBreak(OwnerIdentity owner, World world, int x, int y, int z) {
        return permittedExperience(owner, world, x, y, z) >= 0;
    }

    /** Performs one permission event and one harvest; callbacks cannot make us destroy a replacement block. */
    public static boolean breakWithDrops(OwnerIdentity owner, World world, int x, int y, int z) {
        if (!world.blockExists(x, y, z)) return false;
        var block = world.getBlock(x, y, z);
        int metadata = world.getBlockMetadata(x, y, z);
        int experience = permittedExperience(owner, world, x, y, z);
        if (experience < 0 || world.getBlock(x, y, z) != block || world.getBlockMetadata(x, y, z) != metadata)
            return false;
        boolean creative = owner.getEntity() instanceof EntityPlayer player && player.capabilities.isCreativeMode;
        if (!world.func_147480_a(x, y, z, !creative)) return false;
        if (!creative && experience > 0) block.dropXpOnBlockBreak(world, x, y, z, experience);
        return true;
    }

    private static int permittedExperience(OwnerIdentity owner, World world, int x, int y, int z) {
        if (world.isRemote || !world.blockExists(x, y, z)
            || !SpellBlockDamage.isAllowed(owner, world)
            || !SpellProtections.canEditBlock(owner, world, x, y, z)) return -1;
        var block = world.getBlock(x, y, z);
        if (block.isAir(world, x, y, z) || block.getBlockHardness(world, x, y, z) < 0) return -1;
        if (owner.getEntity() instanceof EntityPlayer player) {
            if (!world.canMineBlock(player, x, y, z) || !player.canPlayerEdit(x, y, z, 1, player.getHeldItem())
                || !BlockInteractions.canInteract(player, world, x, y, z)) return -1;
            var event = new BlockEvent.BreakEvent(x, y, z, world, block, world.getBlockMetadata(x, y, z), player);
            // Mine's potency already supplied its harvest level. The held wand is not a pickaxe;
            // vanilla's tool check would otherwise silently zero every ore's XP.
            event.setExpToDrop(block.getExpDrop(world, world.getBlockMetadata(x, y, z), 0));
            return MinecraftForge.EVENT_BUS.post(event) ? -1 : Math.max(0, event.getExpToDrop());
        }
        return Math.max(0, block.getExpDrop(world, world.getBlockMetadata(x, y, z), 0));
    }

    private SpellBlockBreaking() {}
}
