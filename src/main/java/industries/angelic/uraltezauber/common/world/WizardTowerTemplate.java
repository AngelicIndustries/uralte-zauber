package industries.angelic.uraltezauber.common.world;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagInt;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants.NBT;

import com.github.bsideup.jabel.Desugar;

import industries.angelic.uraltezauber.common.block.ModBlocks;

/** Reads only the block palette and positions of the bundled Redux towers. Never load foreign entity or tile data. */
final class WizardTowerTemplate {

    static final List<String> NAMES = Collections
        .unmodifiableList(Arrays.asList("0", "1", "2", "3", "chest_1", "chest_2", "chest_3"));
    private static final int[] TORCH = { 4, 1, 3, 2 };
    private static final int[] CHEST = { 2, 5, 3, 4 };
    private static final int[] DX = { 0, 1, 0, -1 }, DZ = { -1, 0, 1, 0 };
    private static final WizardTowerTemplate[] CACHE = new WizardTowerTemplate[NAMES.size()];

    @Desugar
    record Piece(int x, int y, int z, Block block, int meta) {

        int rotated(int turns) {
            int direction = (meta + turns) & 3;
            if (block == Blocks.torch) return TORCH[direction];
            if (block == Blocks.chest) return CHEST[direction];
            if (block == Blocks.wooden_door && meta < 8) return (direction + 1) & 3;
            return meta;
        }
    }

    final List<Piece> pieces = new ArrayList<>();
    final int centreX, centreZ, front, height;

    static synchronized WizardTowerTemplate get(int index) {
        if (CACHE[index] == null) {
            String path = "/assets/uraltezauber/structures/wizard_tower_" + NAMES.get(index) + ".nbt";
            try (InputStream in = WizardTowerTemplate.class.getResourceAsStream(path)) {
                if (in == null) throw new IOException("Missing resource " + path);
                CACHE[index] = new WizardTowerTemplate(CompressedStreamTools.readCompressed(in));
            } catch (IOException e) {
                throw new IllegalStateException("Could not load " + path, e);
            }
        }
        return CACHE[index];
    }

    private WizardTowerTemplate(NBTTagCompound tag) {
        NBTTagList states = tag.getTagList("palette", NBT.TAG_COMPOUND);
        NBTTagList blocks = tag.getTagList("blocks", NBT.TAG_COMPOUND);
        Piece door = null;
        int top = 0;
        for (int i = 0; i < blocks.tagCount(); i++) {
            NBTTagCompound entry = blocks.getCompoundTagAt(i);
            NBTTagCompound state = states.getCompoundTagAt(entry.getInteger("state"));
            String name = state.getString("Name");
            NBTTagCompound props = state.getCompoundTag("Properties");
            Block block;
            int meta = 0;
            switch (name) {
                case "minecraft:air" -> block = Blocks.air;
                case "minecraft:planks" -> block = Blocks.planks;
                case "minecraft:bookshelf" -> block = Blocks.bookshelf;
                case "minecraft:cobblestone" -> block = Blocks.cobblestone;
                case "minecraft:glass" -> block = Blocks.glass;
                case "ebwizardry:arcane_workbench" -> block = ModBlocks.LECTERN;
                case "minecraft:wooden_slab" -> {
                    block = Blocks.wooden_slab;
                    if ("top".equals(props.getString("half"))) meta = 8;
                }
                case "minecraft:stained_hardened_clay" -> {
                    block = Blocks.stained_hardened_clay;
                    meta = switch (props.getString("color")) {
                        case "orange" -> 1;
                        case "magenta" -> 2;
                        case "cyan" -> 9;
                        case "blue" -> 11;
                        default -> throw new IllegalArgumentException(state.toString());
                    };
                }
                case "minecraft:wooden_door" -> {
                    block = Blocks.wooden_door;
                    meta = "upper".equals(props.getString("half")) ? ("right".equals(props.getString("hinge")) ? 9 : 8)
                        : facing(props);
                }
                case "minecraft:chest", "minecraft:torch" -> {
                    block = "minecraft:chest".equals(name) ? Blocks.chest : Blocks.torch;
                    meta = facing(props);
                }
                default -> throw new IllegalArgumentException(name);
            }
            NBTTagList pos = entry.getTagList("pos", NBT.TAG_INT);
            Piece piece = new Piece(next(pos), next(pos), next(pos), block, meta);
            pieces.add(piece);
            if (block == Blocks.wooden_door && meta < 8) door = piece;
            top = Math.max(top, piece.y());
        }
        if (door == null) throw new IllegalArgumentException("Tower has no entrance");
        // The side turret in variant 1 shifts the template bounds, but the door is always two blocks from the axis.
        front = door.meta();
        centreX = door.x() - 2 * DX[front];
        centreZ = door.z() - 2 * DZ[front];
        height = top + 1;
    }

    private static int next(NBTTagList pos) {
        return ((NBTTagInt) pos.removeTag(0)).func_150287_d();
    }

    private static int facing(NBTTagCompound props) {
        return switch (props.getString("facing")) {
            case "north" -> 0;
            case "east" -> 1;
            case "south" -> 2;
            case "west" -> 3;
            default -> throw new IllegalArgumentException(props.toString());
        };
    }
}
