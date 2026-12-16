package industries.angelic.uraltezauber.common.world;

import java.util.List;
import java.util.Random;

import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.MapGenStructureData;
import net.minecraft.world.gen.structure.MapGenStructureIO;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureComponent;
import net.minecraft.world.gen.structure.StructureVillagePieces;
import net.minecraft.world.gen.structure.StructureVillagePieces.PieceWeight;
import net.minecraft.world.gen.structure.StructureVillagePieces.Start;

import cpw.mods.fml.common.registry.VillagerRegistry;
import industries.angelic.uraltezauber.config.WorldgenConfig;

/** A reserved roadside plot in the Forge village pool, also used by Village Names. */
public final class VillageWizardTower extends StructureVillagePieces.Village {

    private static final int WIDTH = 9;
    private static final int CENTRE = WIDTH / 2;
    private boolean tall;
    private int built;

    public static void register() {
        MapGenStructureIO.func_143031_a(VillageWizardTower.class, "UZTower");
        VillagerRegistry.instance()
            .registerVillageCreationHandler(new Handler());
    }

    /** Both village generators save planned plots under Village, including streets still waiting to populate. */
    static boolean overlaps(World world, int x, int z) {
        MapGenStructureData villages = (MapGenStructureData) world.perWorldStorage
            .loadData(MapGenStructureData.class, "Village");
        if (villages == null) return false;
        NBTTagCompound starts = villages.func_143041_a();
        // Match MapGenBase's eight-chunk planning radius without scanning every village ever explored.
        int cx = x >> 4, cz = z >> 4;
        for (int i = cx - 8; i <= cx + 8; i++) for (int j = cz - 8; j <= cz + 8; j++) {
            String key = MapGenStructureData.func_143042_b(i, j);
            if (!starts.hasKey(key, 10)) continue;
            NBTTagCompound village = starts.getCompoundTag(key);
            if (!village.getBoolean("Valid")) continue;
            int[] box = village.getIntArray("BB");
            if (box.length == 6 && new StructureBoundingBox(box).intersectsWith(x - 6, z - 6, x + 6, z + 6))
                return true;
        }
        return false;
    }

    private static final class Handler implements VillagerRegistry.IVillageCreationHandler {

        @Override
        public PieceWeight getVillagePieceWeight(Random random, int size) {
            int chance = WorldgenConfig.villageTowerChance;
            // Vanilla and Village Names both remove entries with a zero limit before picking plots.
            boolean eligible = chance > 0 && random.nextInt(100) < chance;
            return new PieceWeight(VillageWizardTower.class, 20, eligible ? 1 : 0);
        }

        @Override
        public Class<?> getComponentClass() {
            return VillageWizardTower.class;
        }

        @Override
        @SuppressWarnings("rawtypes")
        public Object buildComponent(PieceWeight weight, Start start, List pieces, Random random, int x, int y, int z,
            int facing, int depth) {
            StructureBoundingBox box = StructureBoundingBox
                .getComponentToAddBoundingBox(x, y, z, 0, 0, 0, WIDTH, WizardTowerGenerator.HEIGHT, WIDTH, facing);
            if (!canVillageGoDeeper(box) || StructureComponent.findIntersecting(pieces, box) != null) return null;
            return new VillageWizardTower(start, depth, box, facing, random.nextBoolean());
        }
    }

    /** Used by MapGenStructureIO when a village spans more than one play session. */
    public VillageWizardTower() {}

    private VillageWizardTower(Start start, int depth, StructureBoundingBox box, int facing, boolean tall) {
        super(start, depth);
        coordBaseMode = facing;
        boundingBox = box;
        this.tall = tall;
    }

    @Override
    protected void func_143012_a(NBTTagCompound tag) {
        super.func_143012_a(tag);
        tag.setBoolean("Tall", tall);
        tag.setInteger("Built", built);
    }

    @Override
    protected void func_143011_b(NBTTagCompound tag) {
        super.func_143011_b(tag);
        tall = tag.getBoolean("Tall");
        built = tag.getInteger("Built");
    }

    @Override
    public boolean addComponentParts(World world, Random random, StructureBoundingBox clip) {
        // A 9x9 plot intersects at most four 16x16 population boxes. Never refill a completed study.
        int part = 1 << ((clip.minX > boundingBox.minX ? 1 : 0) | (clip.minZ > boundingBox.minZ ? 2 : 0));
        if ((built & part) != 0 || !boundingBox.intersectsWith(clip)) return true;
        if (field_143015_k < 0) {
            field_143015_k = getAverageGroundLevel(world, clip);
            if (field_143015_k < 0 || field_143015_k + WizardTowerGenerator.HEIGHT > world.getActualHeight())
                return false;
            boundingBox.offset(0, field_143015_k - boundingBox.minY, 0);
        }
        // The two plain, single-spire Redux studies fit the plot and always have neutral residents.
        for (int u = -2; u <= 2; u++) for (int v = -2; v <= 2; v++) {
            if (Math.abs(u) + Math.abs(v) > 3) continue;
            func_151554_b(world, Blocks.cobblestone, 0, CENTRE + u, -1, CENTRE + v, clip);
        }
        func_151554_b(world, Blocks.cobblestone, 0, CENTRE, -1, 1, clip);
        func_151554_b(world, Blocks.cobblestone, 0, CENTRE, -2, 0, clip);
        WizardTowerGenerator.placeVillage(
            world,
            getXWithOffset(CENTRE, CENTRE),
            boundingBox.minY,
            getZWithOffset(CENTRE, CENTRE),
            coordBaseMode,
            tall ? 2 : 0,
            clip);
        clearCurrentPositionBlocksUpwards(world, CENTRE, 0, 0, clip);
        placeBlockAtCurrentPosition(world, Blocks.gravel, 0, CENTRE, -1, 0, clip);
        built |= part;
        return true;
    }
}
