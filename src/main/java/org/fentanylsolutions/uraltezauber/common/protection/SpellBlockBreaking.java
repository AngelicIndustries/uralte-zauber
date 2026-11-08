package org.fentanylsolutions.uraltezauber.common.protection;

import java.util.ArrayList;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.world.BlockEvent;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.mixins.early.MixinBlockSilkDrop;

/** One block-edit gate shared by terrain spells; callers revalidate state after external hooks. */
public final class SpellBlockBreaking {

    public static boolean canBreak(OwnerIdentity owner, World world, int x, int y, int z) {
        return permittedExperience(owner, world, x, y, z) >= 0;
    }

    /** Performs one permission event and one harvest; callbacks cannot make us destroy a replacement block. */
    public static boolean breakWithDrops(OwnerIdentity owner, World world, int x, int y, int z) {
        return breakWithDrops(owner, world, x, y, z, false);
    }

    /**
     * As {@link #breakWithDrops(OwnerIdentity, World, int, int, int)}; with {@code silkTouch}, a block that allows it
     * drops itself and no experience, as with a Silk Touch tool.
     */
    public static boolean breakWithDrops(OwnerIdentity owner, World world, int x, int y, int z, boolean silkTouch) {
        if (!world.blockExists(x, y, z)) return false;
        var block = world.getBlock(x, y, z);
        int metadata = world.getBlockMetadata(x, y, z);
        int experience = permittedExperience(owner, world, x, y, z);
        if (experience < 0 || world.getBlock(x, y, z) != block || world.getBlockMetadata(x, y, z) != metadata)
            return false;
        boolean creative = owner.getEntity() instanceof EntityPlayer player && player.capabilities.isCreativeMode;
        if (silkTouch && !creative
            && owner.getEntity() instanceof EntityPlayer player
            && block.canSilkHarvest(world, player, x, y, z, metadata))
            return breakSilkily(world, player, block, metadata, x, y, z);
        if (!world.func_147480_a(x, y, z, !creative)) return false;
        if (!creative && experience > 0) block.dropXpOnBlockBreak(world, x, y, z, experience);
        return true;
    }

    /** Breaks a block as {@code destroyBlock} does, but drops the block itself through Forge's harvest event. */
    private static boolean breakSilkily(World world, EntityPlayer player, Block block, int metadata, int x, int y,
        int z) {
        ArrayList<ItemStack> drops = new ArrayList<>();
        ItemStack stack = ((MixinBlockSilkDrop) block).uraltezauber$createStackedBlock(metadata);
        if (stack != null) drops.add(stack);
        float chance = ForgeEventFactory
            .fireBlockHarvesting(drops, world, block, x, y, z, metadata, 0, 1, true, player);
        world.playAuxSFX(2001, x, y, z, Block.getIdFromBlock(block) + (metadata << 12));
        if (!world.setBlockToAir(x, y, z)) return false;
        if (!world.getGameRules()
            .getGameRuleBooleanValue("doTileDrops")) return true;
        for (ItemStack drop : drops) {
            if (drop == null || world.rand.nextFloat() > chance) continue;
            EntityItem item = new EntityItem(
                world,
                x + world.rand.nextFloat() * .7 + .15,
                y + world.rand.nextFloat() * .7 + .15,
                z + world.rand.nextFloat() * .7 + .15,
                drop);
            item.delayBeforeCanPickup = 10;
            world.spawnEntityInWorld(item);
        }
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
