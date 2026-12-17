package industries.angelic.uraltezauber.compat.roguelike;

import java.util.Random;
import java.util.Set;
import java.util.function.Function;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenerator;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.ForgeDirection;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameRegistry;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.SpellTier;
import industries.angelic.uraltezauber.api.spell.SpellTreasure;
import industries.angelic.uraltezauber.common.block.ModBlocks;
import industries.angelic.uraltezauber.common.tile.TileEntityLectern;
import industries.angelic.uraltezauber.config.WorldgenConfig;

/** A furnished library in a themed hall supplied by Roguelike Dungeons. */
public final class MageHall extends WorldGenerator {

    private static Block pamCandle, creativeCandle, unlitCandle;
    private final Set<ForgeDirection> doors;
    public static boolean enabled;

    public static void register() {
        if (!Loader.isModLoaded("Roguelike")) return;
        try {
            // Older versions of the optional mod have no room registration API.
            if (WorldgenConfig.wizardTrialRarity > 0) Class.forName("greymerk.roguelike.api.DungeonRooms")
                .getMethod("register", String.class, int.class, int.class, Function.class)
                .invoke(
                    null,
                    "uraltezauber:mage_hall",
                    3,
                    WorldgenConfig.wizardTrialRarity,
                    (Function<Set<ForgeDirection>, WorldGenerator>) MageHall::new);
        } catch (ReflectiveOperationException | LinkageError e) {
            UralteZauber.LOG.warn("Skipping wizard trials, Roguelike Dungeons hall API unavailable", e);
            return;
        }
        pamCandle = GameRegistry.findBlock("harvestcraft", "pamcandleDeco1");
        unlitCandle = GameRegistry.findBlock("adventuraarcanacore", "unlit_white_candle");
        // Only place permanent flames when the ordinary bare wick is also available.
        if (unlitCandle != null)
            creativeCandle = GameRegistry.findBlock("adventuraarcanacore", "creative_white_candle");
        MinecraftForge.EVENT_BUS.register(new WizardTrial.Events());
        enabled = true;
    }

    static NBTTagCompound state(TileEntity tile) {
        return tile instanceof TileEntityLectern lectern ? lectern.trial() : null;
    }

    private MageHall(Set<ForgeDirection> doors) {
        this.doors = doors;
    }

    @Override
    public boolean generate(World world, Random random, int x, int y, int z) {
        if (world.isRemote || doors.isEmpty() || !world.isAirBlock(x, y, z)) return false;
        ItemStack book = SpellTreasure.draw(random, SpellTier.ADVANCED, SpellTier.MASTER, false);
        if (book == null) return false;
        NBTTagCompound state = new NBTTagCompound();
        int exits = 0;
        for (ForgeDirection dir : doors) exits |= 1 << dir.ordinal();
        state.setInteger("doors", exits);
        ForgeDirection entry = doors.iterator()
            .next();
        int facing = entry == ForgeDirection.NORTH ? 0
            : entry == ForgeDirection.EAST ? 1 : entry == ForgeDirection.SOUTH ? 2 : 3;
        if (!world.setBlock(x, y, z, ModBlocks.LECTERN, facing, 2)) return false;
        if (!(world.getTileEntity(x, y, z) instanceof TileEntityLectern lectern)) {
            world.setBlockToAir(x, y, z);
            return false;
        }

        lectern.setStack(book);
        lectern.setTrial(state);

        Block candle = creativeCandle != null ? creativeCandle : pamCandle;
        // A tiled octagon with a clear path between the candles on each diagonal.
        for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++) {
            int a = Math.abs(dx), b = Math.abs(dz);
            int radius = Math.max(a, b);
            if (radius <= 4) {
                boolean rim = radius == 4 && a + b <= 6 || a + b == 6;
                boolean light = a + b == 2 && radius == 1;
                put(
                    world,
                    x + dx,
                    y - 1,
                    z + dz,
                    rim ? Blocks.planks : light ? Blocks.quartz_block : Blocks.stonebrick,
                    rim ? 5 : light ? 0 : a == b ? 3 : 0);
            }
            if (inRing(a, b)) {
                if (candle != null) put(world, x + dx, y, z + dz, candle, 5);
                else {
                    // Real power keeps the inset lamps lit through neighbour updates and reloads.
                    put(world, x + dx, y - 3, z + dz, Blocks.stonebrick, 0);
                    put(world, x + dx, y - 2, z + dz, Blocks.lever, 13);
                    put(world, x + dx, y - 1, z + dz, Blocks.lit_redstone_lamp, 0);
                }
            }
            if (radius != 5) continue;
            int offset = Math.min(a, b);
            if (offset < 2
                && (dx == 5 && doors.contains(ForgeDirection.EAST) || dx == -5 && doors.contains(ForgeDirection.WEST)
                    || dz == 5 && doors.contains(ForgeDirection.SOUTH)
                    || dz == -5 && doors.contains(ForgeDirection.NORTH)))
                continue;
            boolean post = offset == 2 || offset == 5;
            for (int h = 0; h < 6; h++) {
                Block block = post ? Blocks.log2 : h == 0 || h >= 4 ? Blocks.planks : Blocks.bookshelf;
                put(world, x + dx, y + h, z + dz, block, block == Blocks.log2 ? 1 : block == Blocks.planks ? 5 : 0);
            }
            if (post) {
                // A hidden switch powers the solid lintel block immediately above the lamp.
                put(world, x + dx, y + 6, z + dz, Blocks.lever, 13);
                put(world, x + dx, y + 4, z + dz, Blocks.lit_redstone_lamp, 0);
            }
        }
        UralteZauber.debug("Mage hall at " + x + ", " + y + ", " + z);
        return true;
    }

    private static boolean inRing(int dx, int dz) {
        int radiusSquared = dx * dx + dz * dz;
        return radiusSquared == 8 || radiusSquared == 9;
    }

    static void lights(TileEntity desk, boolean on) {
        World world = desk.getWorldObj();
        for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++) {
            int a = Math.abs(dx), b = Math.abs(dz);
            boolean ring = inRing(a, b);
            if (!ring && (Math.max(a, b) != 5 || Math.min(a, b) != 2 && Math.min(a, b) != 5)) continue;
            int x = desk.xCoord + dx, z = desk.zCoord + dz;
            if (ring && !on && unlitCandle != null) {
                // Older halls used Pam's lit candle. Never replace a missing candle or relight one on reset.
                Block current = world.getBlock(x, desk.yCoord, z);
                if (current == creativeCandle || current == pamCandle) {
                    int facing = world.getBlockMetadata(x, desk.yCoord, z);
                    world.setBlock(x, desk.yCoord, z, unlitCandle, facing, 2);
                }
            }
            int y = desk.yCoord + (ring ? -1 : 4);
            int switchY = desk.yCoord + (ring ? -2 : 6);
            Block lamp = world.getBlock(x, y, z);
            if (lamp != Blocks.lit_redstone_lamp && lamp != Blocks.redstone_lamp) continue;
            if (world.getBlock(x, switchY, z) != Blocks.lever) continue;
            world.setBlockMetadataWithNotify(x, switchY, z, on ? 13 : 5, 2);
            world.setBlock(x, y, z, on ? Blocks.lit_redstone_lamp : Blocks.redstone_lamp, 0, 2);
        }
    }

    private static void put(World world, int x, int y, int z, Block block, int meta) {
        if (world.getTileEntity(x, y, z) == null) world.setBlock(x, y, z, block, meta, 2);
    }
}
