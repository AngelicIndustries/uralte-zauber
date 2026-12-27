package industries.angelic.uraltezauber.common.world;

import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockFlower;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraftforge.common.util.ForgeDirection;

import cpw.mods.fml.common.IWorldGenerator;
import industries.angelic.uraltezauber.api.spell.SpellTier;
import industries.angelic.uraltezauber.common.block.ModBlocks;
import industries.angelic.uraltezauber.common.entity.EntityEvilWizard;
import industries.angelic.uraltezauber.common.entity.EntityWizard;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.tile.TileEntityArcaneWorkbench;
import industries.angelic.uraltezauber.common.tile.TileEntityLectern;
import industries.angelic.uraltezauber.config.WorldgenConfig;

/** One candidate per region, inset from the edges so neighbouring towers never share a border. */
public final class WizardTowerGenerator implements IWorldGenerator {

    public static final int HEIGHT = 26;
    public static final List<String> VARIANTS = WizardTowerTemplate.NAMES;

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkProvider generator,
        IChunkProvider provider) {
        int spacing = WorldgenConfig.wizardTowerSpacing;
        if (world.provider.dimensionId != 0 || spacing <= 0) return;
        int regionX = Math.floorDiv(chunkX, spacing), regionZ = Math.floorDiv(chunkZ, spacing);
        Random site = new Random(world.getSeed() + 341873128712L * regionX + 132897987541L * regionZ + 47129);
        int margin = spacing / 4;
        int span = spacing - 2 * margin;
        if (Math.floorMod(chunkX, spacing) != margin + site.nextInt(span)
            || Math.floorMod(chunkZ, spacing) != margin + site.nextInt(span)) return;
        // Even the projecting eaves and approach stay inside this chunk.
        int x = chunkX * 16 + 8, z = chunkZ * 16 + 8;
        placeNaturally(world, x, z, site.nextInt(4));
    }

    public static boolean placeNaturally(World world, int x, int z, int facing) {
        if (VillageWizardTower.overlaps(world, x, z)) return false;
        int surface = world.getTopSolidOrLiquidBlock(x, z);
        int y = surface;
        for (int i = -2; i <= 2; i++) for (int k = -2; k <= 2; k++) {
            if (Math.abs(i) + Math.abs(k) > 3) continue;
            int ground = world.getTopSolidOrLiquidBlock(x + i, z + k);
            if (Math.abs(surface - ground) > 2) return false;
            y = Math.max(y, ground);
        }
        return new Tower(world, x, y, z, facing).build(true, -1);
    }

    /** The command uses the same plan, including its clearance check, on constructed floors too. */
    public static boolean placeFromCommand(World world, int x, int y, int z, int facing, int variant) {
        return new Tower(world, x, y, z, facing).build(false, variant);
    }

    /** Village plots have their own foundation and are populated one chunk at a time. */
    static void placeVillage(World world, int x, int y, int z, int facing, int variant, StructureBoundingBox clip) {
        new Tower(world, x, y, z, facing).construct(WizardTowerTemplate.get(variant), clip);
    }

    private static final class Tower {

        private static final int[] COS = { 1, 0, -1, 0 };
        private static final int[] SIN = { 0, 1, 0, -1 };
        private static final int[] STAIRS = { 2, 1, 3, 0 };
        private static final ForgeDirection[] SIDES = { ForgeDirection.NORTH, ForgeDirection.EAST, ForgeDirection.SOUTH,
            ForgeDirection.WEST };
        private final World world;
        private final int x, y, z, facing;
        private final Random rng;

        Tower(World world, int x, int y, int z, int facing) {
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
            this.facing = facing & 3;
            rng = new Random(world.getSeed() ^ x * 341873128712L ^ z * 132897987541L);
        }

        private boolean clear(int bx, int by, int bz) {
            Block b = world.getBlock(bx, by, bz);
            if (b == Blocks.air) return true;
            if (b.getMaterial()
                .isLiquid() || world.getTileEntity(bx, by, bz) != null) return false;
            // Biomic grass sprouts use non-replaceable Material.plants, like saplings and crops.
            return b.isReplaceable(world, bx, by, bz) || b instanceof BlockFlower
                || b == Blocks.double_plant
                || "biomic:ru_tinted_plants".equals(Block.blockRegistry.getNameForObject(b));
        }

        private int ground(int bx, int bz, boolean natural) {
            for (int h = -1; h >= -3; h--) {
                if (clear(bx, y + h, bz)) continue;
                Block b = world.getBlock(bx, y + h, bz);
                if (natural && b != Blocks.grass
                    && b != Blocks.dirt
                    && b != Blocks.stone
                    && b != Blocks.sand
                    && b != Blocks.gravel) return -4;
                return b.getMaterial()
                    .blocksMovement() ? h : -4;
            }
            return -4;
        }

        boolean build(boolean natural, int variant) {
            WizardTowerTemplate plan = WizardTowerTemplate.get(variant < 0 ? rng.nextInt(VARIANTS.size()) : variant);
            if (y < 3 || y + plan.height > world.getActualHeight()) return false;
            int rotation = (facing - plan.front) & 3;
            int dx = SIN[facing], dz = -COS[facing];
            // Validate the foundation, the stairs and all the air inside the rooms before changing the site.
            int[][] footing = new int[5][5];
            for (int u = -2; u <= 2; u++) for (int v = -2; v <= 2; v++) {
                if (Math.abs(u) + Math.abs(v) > 3) continue;
                int h = ground(x + u, z + v, natural);
                if (h < -3) return false;
                footing[u + 2][v + 2] = h;
            }
            int step = ground(x + 3 * dx, z + 3 * dz, natural);
            int path = ground(x + 4 * dx, z + 4 * dz, natural);
            if (step < -3 || path < -2) return false;
            if (!clear(x + 3 * dx, y, z + 3 * dz) || !clear(x + 4 * dx, y, z + 4 * dz)) return false;
            for (WizardTowerTemplate.Piece piece : plan.pieces) {
                int u = piece.x() - plan.centreX, v = piece.z() - plan.centreZ;
                if (!clear(
                    x + u * COS[rotation] - v * SIN[rotation],
                    y + piece.y(),
                    z + u * SIN[rotation] + v * COS[rotation])) return false;
            }
            for (int u = -2; u <= 2; u++) for (int v = -2; v <= 2; v++) {
                for (int h = footing[u + 2][v + 2] + 1; h < 0; h++)
                    world.setBlock(x + u, y + h, z + v, Blocks.cobblestone, 0, 2);
            }
            if (!world.isAirBlock(x + 4 * dx, y, z + 4 * dz)) world.setBlockToAir(x + 4 * dx, y, z + 4 * dz);
            for (int h = step + 1; h < 0; h++) world.setBlock(x + 3 * dx, y + h, z + 3 * dz, Blocks.cobblestone, 0, 2);
            if (path == -2) world.setBlock(x + 4 * dx, y - 1, z + 4 * dz, Blocks.stone_brick_stairs, STAIRS[facing], 2);
            construct(plan, null);
            return true;
        }

        private void construct(WizardTowerTemplate plan, StructureBoundingBox clip) {
            int rotation = (facing - plan.front) & 3;
            int stepX = x + 3 * SIN[facing], stepZ = z - 3 * COS[facing];
            if (clip == null || clip.isVecInside(stepX, y, stepZ))
                world.setBlock(stepX, y, stepZ, Blocks.stone_brick_stairs, STAIRS[facing], 2);
            ItemStack book = SpellBookLoot.draw(rng, SpellTier.NOVICE, SpellTier.NOVICE);
            if (book == null) book = SpellBookLoot.draw(rng, SpellTier.APPRENTICE, SpellTier.MASTER);
            TileEntityLectern desk = null;
            for (WizardTowerTemplate.Piece piece : plan.pieces) {
                int u = piece.x() - plan.centreX, v = piece.z() - plan.centreZ;
                int bx = x + u * COS[rotation] - v * SIN[rotation], by = y + piece.y(),
                    bz = z + u * SIN[rotation] + v * COS[rotation];
                Block block = piece.block();
                if (block == Blocks.torch) {
                    hang(bx, by, bz, (piece.meta() + rotation) & 3, piece.rotated(rotation), clip);
                    continue;
                }
                if (clip != null && !clip.isVecInside(bx, by, bz)) continue;
                int meta = block == ModBlocks.LECTERN ? (facing + 2) & 3 : piece.rotated(rotation);
                world.setBlock(bx, by, bz, block, meta, 2);
                if (block == ModBlocks.LECTERN) {
                    desk = (TileEntityLectern) world.getTileEntity(bx, by, bz);
                    desk.setStack(book);
                } else if (block == ModBlocks.ARCANE_WORKBENCH) {
                    if (world.getTileEntity(bx, by, bz) instanceof TileEntityArcaneWorkbench bench) furnish(bench);
                } else if (block == Blocks.chest) {
                    world.setBlockMetadataWithNotify(bx, by, bz, meta, 2);
                    TileEntityChest chest = (TileEntityChest) world.getTileEntity(bx, by, bz);
                    chest.setInventorySlotContents(2 + rng.nextInt(4), new ItemStack(Items.paper, 2 + rng.nextInt(4)));
                    chest.setInventorySlotContents(11 + rng.nextInt(4), new ItemStack(ModItems.MAGIC_CRYSTAL));
                    chest.setInventorySlotContents(20 + rng.nextInt(4), new ItemStack(Items.feather));
                }
            }
            if (desk != null) settle(desk, plan.hostile, clip);
        }

        /**
         * A torch drops off without its wall, which a village may build with another chunk. It goes up with whichever
         * of the two comes last.
         */
        private void hang(int bx, int by, int bz, int direction, int meta, StructureBoundingBox clip) {
            int wallX = bx - SIN[direction], wallZ = bz + COS[direction];
            if (clip != null && !clip.isVecInside(bx, by, bz) && !clip.isVecInside(wallX, by, wallZ)) return;
            ForgeDirection side = SIDES[direction];
            if (world.isSideSolid(wallX, by, wallZ, side, false)) world.setBlock(bx, by, bz, Blocks.torch, meta, 2);
        }

        private void furnish(TileEntityArcaneWorkbench bench) {
            // Independent of the resident, chest rolls and village chunk order.
            Random parts = new Random(
                world.getSeed() ^ bench.xCoord * 341873128712L
                    ^ bench.zCoord * 132897987541L
                    ^ bench.yCoord * 42317861L);
            if (parts.nextInt(3) != 0) return;
            // Face the shelves from the middle of the room, using the player's yaw convention.
            bench.assembly.layOut((facing + 3) & 3, WandLoot.pommel(parts), WandLoot.woodenRod(parts));
        }

        private void settle(TileEntityLectern desk, boolean hostile, StructureBoundingBox clip) {
            // Stand beside the desk, clear of the spiral stairwell and the visitor's path.
            int floor = desk.yCoord;
            for (int side : new int[] { 1, -1 }) {
                int bx = desk.xCoord + side * COS[facing], bz = desk.zCoord + side * SIN[facing];
                // Both sides are clear in village layouts. Use the side in the lectern's population box.
                if (clip != null && !clip.isVecInside(bx, floor, bz)) continue;
                if (!World.doesBlockHaveSolidTopSurface(world, bx, floor - 1, bz) || !world.isAirBlock(bx, floor, bz)
                    || !world.isAirBlock(bx, floor + 1, bz)) continue;
                EntityWizard mage = hostile ? new EntityEvilWizard(world) : new EntityWizard(world);
                mage.equip(rng);
                mage.setHomeArea(x, floor, z, 8);
                mage.setLocationAndAngles(bx + .5, floor, bz + .5, 90 * facing, 0);
                mage.rotationYawHead = mage.renderYawOffset = mage.rotationYaw;
                if (world.spawnEntityInWorld(mage) && !hostile) desk.claimBook(mage);
                return;
            }
        }
    }
}
