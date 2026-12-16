package industries.angelic.uraltezauber.common.magic;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.common.block.BlockCrystalSource;
import industries.angelic.uraltezauber.common.block.BlockManaWell;
import industries.angelic.uraltezauber.common.casting.ItemsInUse;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.protection.BlockInteractions;
import industries.angelic.uraltezauber.common.protection.SpellBlockBreaking;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.common.tile.TileEntityManaSource;

/** One uninterrupted use of a wand. The source owns its mana, the mage owns the intake limit. */
public final class CrystalTap {

    public static final ResourceLocation EFFECT = SpellIds.parse("crystal_tap");

    private final World world;
    private final int x, y, z;
    private final ItemStack wand;
    private final Block block;
    private TileEntityManaSource source;
    private MovingObjectPosition hit;
    private int flowTicks;

    private CrystalTap(EntityPlayer mage, int x, int y, int z, Block block) {
        world = mage.worldObj;
        this.x = x;
        this.y = y;
        this.z = z;
        this.block = block;
        wand = mage.getHeldItem();
    }

    static CrystalTap begin(EntityPlayer mage, int x, int y, int z) {
        World world = mage.worldObj;
        Block block = world.getBlock(x, y, z);
        if (world.isRemote || mage.isUsingItem()
            || mage.getHeldItem() == null
            || !(mage.getHeldItem()
                .getItem() instanceof WandItem)
            || !BlockCrystalSource.isSource(block)) return null;

        CrystalTap tap = new CrystalTap(mage, x, y, z, block);
        if (!tap.aimed(mage)) return null;
        // Drawing from a well is a use. Drawing from a crystal commits it to crumbling.
        if (block instanceof BlockManaWell) {
            if (!BlockInteractions.canInteract(mage, world, x, y, z)
                || !(world.getTileEntity(x, y, z) instanceof TileEntityManaSource well)
                || well.remaining() <= 0) return null;
            tap.source = well;
        } else if (!SpellBlockBreaking.canBreak(OwnerIdentity.of(mage), world, x, y, z)
            || world.getBlock(x, y, z) != block) return null;
        mage.setItemInUse(tap.wand, tap.wand.getMaxItemUseDuration());
        return ItemsInUse.of(mage) == tap.wand ? tap : null;
    }

    private boolean aimed(EntityPlayer mage) {
        if (mage.worldObj != world || !mage.isEntityAlive()
            || mage.isSneaking()
            || mage.getHeldItem() != wand
            || !world.blockExists(x, y, z)) return false;
        Vec3 eye = Vec3.createVectorHelper(mage.posX, mage.posY + mage.getEyeHeight(), mage.posZ);
        Vec3 look = mage.getLookVec();
        hit = world.rayTraceBlocks(eye, eye.addVector(look.xCoord * 5, look.yCoord * 5, look.zCoord * 5));
        return hit != null && hit.blockX == x && hit.blockY == y && hit.blockZ == z && world.getBlock(x, y, z) == block;
    }

    boolean tick(EntityPlayer mage, MagicStats stats, double free) {
        if (ItemsInUse.of(mage) != wand || !aimed(mage)
            || stats.getReserve() >= stats.getCapacity()
            || source != null && (source.isInvalid() || world.getTileEntity(x, y, z) != source)) return false;
        if (free <= 0) return true;
        if (source == null) {
            int meta = world.getBlockMetadata(x, y, z);
            if ((meta & BlockCrystalSource.TAPPED) == 0
                && !world.setBlockMetadataWithNotify(x, y, z, meta | BlockCrystalSource.TAPPED, 2)) return false;
            if (!(world.getTileEntity(x, y, z) instanceof TileEntityManaSource crystal)) return false;
            source = crystal;
        }
        double amount = source.draw(Math.min(free, stats.getCapacity() - stats.getReserve()));
        if (amount <= 0) return false;
        stats.setReserve(stats.getReserve() + amount);
        if (flowTicks++ % 3 == 0) {
            Vec3 point = hit.hitVec;
            UralteZauberNetwork.sendSpellEntityEffect(EFFECT, mage, point.xCoord, point.yCoord, point.zCoord);
        }
        return source.remaining() > 0 && stats.getReserve() < stats.getCapacity();
    }

    void end(EntityPlayer mage) {
        if (ItemsInUse.of(mage) == wand) mage.clearItemInUse();
    }
}
