package industries.angelic.uraltezauber.compat.waila;

import java.util.List;
import java.util.Locale;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.common.block.BlockCrystalFlower;
import industries.angelic.uraltezauber.common.block.BlockCrystalSource;
import industries.angelic.uraltezauber.common.block.BlockManaWell;
import industries.angelic.uraltezauber.common.tile.TileEntityManaSource;
import industries.angelic.uraltezauber.common.tile.TileEntityManaWell;
import industries.angelic.uraltezauber.config.GameplayConfig;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import mcp.mobius.waila.api.IWailaDataProvider;
import mcp.mobius.waila.api.IWailaRegistrar;

/** Loaded through Waila's IMC callback only. Its server query gives finer readings than the crack texture. */
public final class ManaSourceProvider implements IWailaDataProvider {

    public static void register(IWailaRegistrar registrar) {
        ManaSourceProvider provider = new ManaSourceProvider();
        for (Class<?> type : new Class<?>[] { BlockCrystalSource.class, BlockCrystalFlower.class,
            BlockManaWell.class }) {
            registrar.registerBodyProvider(provider, type);
            registrar.registerNBTProvider(provider, type);
        }
    }

    @Override
    public NBTTagCompound getNBTData(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x,
        int y, int z) {
        if (UralteZauber.isDebugMode() && tile instanceof TileEntityManaSource source)
            tag.setDouble("uzMana", source.remaining());
        return tag;
    }

    @Override
    public List<String> getWailaBody(ItemStack stack, List<String> lines, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        if (!UralteZauber.isDebugMode()) return lines;
        Block block = accessor.getBlock();
        TileEntity tile = accessor.getTileEntity();
        double capacity, remaining;
        if (tile instanceof TileEntityManaSource source) {
            capacity = source.capacity();
            NBTTagCompound data = accessor.getNBTData();
            remaining = data != null && data.hasKey("uzMana") ? data.getDouble("uzMana") : source.remaining();
        } else {
            // Fresh ore, flowers and storage blocks do not allocate a tile until the first transfer.
            int count = block instanceof BlockCrystalSource crystal ? crystal.crystalCount()
                : block instanceof BlockCrystalFlower ? 1 : 0;
            if (count == 0) return lines;
            remaining = capacity = (double) count * GameplayConfig.manaPerMagicCrystal;
        }
        lines.add(
            StatCollector.translateToLocalFormatted(
                "waila.uraltezauber.mana_source",
                number(remaining),
                number(capacity),
                number(100 * remaining / capacity)));
        if (tile instanceof TileEntityManaWell well) lines.add(
            StatCollector.translateToLocalFormatted("waila.uraltezauber.mana_well", number(well.recoveryPerSecond())));
        return lines;
    }

    private static String number(double value) {
        return value == Math.rint(value) ? Long.toString((long) value) : String.format(Locale.ROOT, "%.2f", value);
    }

    @Override
    public ItemStack getWailaStack(IWailaDataAccessor accessor, IWailaConfigHandler config) {
        return null;
    }

    @Override
    public List<String> getWailaHead(ItemStack stack, List<String> lines, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        return lines;
    }

    @Override
    public List<String> getWailaTail(ItemStack stack, List<String> lines, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        return lines;
    }
}
