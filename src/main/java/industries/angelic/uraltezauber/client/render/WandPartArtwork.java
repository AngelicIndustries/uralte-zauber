package industries.angelic.uraltezauber.client.render;

import java.awt.image.BufferedImage;
import java.util.function.Function;

import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.common.wand.WandMaterial;

/** Loose components have their own inventory-scale silhouettes. Rows run from dark edges to bright facets. */
final class WandPartArtwork {

    private WandPartArtwork() {}

    // Fallbacks for packs without the source material, and the custom Starfire, Finality and debug finishes.
    private static final int[] COPPER = { 0x63291d, 0x973f22, 0xc86134, 0xe38554, 0xffb97f, 0xffefd6 };
    private static final int[] IRON = { 0x38414d, 0x656976, 0x888e99, 0xb2bac1, 0xd9dee2, 0xffffff };
    private static final int[] OAK = { 0x39220d, 0x63401b, 0x92602b, 0xab7534, 0xca9852, 0xe1bc75 };
    private static final int[] SPRUCE = { 0x281613, 0x47251c, 0x633720, 0x7d472a, 0x986137, 0xb6814e };
    private static final int[] BLAZE = { 0x953300, 0xae3c00, 0xb9931c, 0xffc100, 0xfff32d, 0xfff87e };
    private static final int[] EMERALD = { 0x08412c, 0x08703d, 0x13ab5e, 0x28ce70, 0x73f49f, 0xd6ffdd };
    private static final int[] AMETHYST = { 0x382060, 0x61358f, 0x8651be, 0xb080e5, 0xdba5ff, 0xffedff };
    private static final int[] DEBUG_PROGRESSION = new int[6]; // Solid black at every shade.
    private static final int[] DIAMOND = { 0x074753, 0x0c788a, 0x20b8be, 0x5ce1dd, 0xa1fffa, 0xf4ffff };

    private static final int[] STAR = { 0x39466c, 0x5465ac, 0x88b3d0, 0xd1edff, 0xfff6ab, 0xffffff };
    private static final int[] VALKYRIE = { 0x453645, 0x827277, 0xb5a897, 0xe3dfcf, 0xfcf9ec, 0xffffff };
    private static final int[] STARFIRE = { 0x563672, 0x975a9e, 0xce83ba, 0xffcb8f, 0xfff6bb, 0xffffff };
    private static final int[] FIERY = { 0x4e111a, 0x8b2015, 0xd3440c, 0xff801b, 0xffcc63, 0xfff2b3 };
    // Dimensional Doors' Fabric of Finality: silver-blue warp crossed by plum and rose threads.
    private static final int[] FINALITY = { 0x504d5b, 0x6e6587, 0x81899f, 0x9faac3, 0xd3d7de, 0x4d2c56, 0xab6a92,
        0x7a0049 };
    private static final String[] WEAVE = { "0430", "1230", "5640", "1765", "0430", "1340", "0325", "5675" };

    /** Four pixels across the diagonal rod, of which the wand exposes the last three. */
    static int rodTone(WandMaterial part, int u, int v, int tone) {
        int across = u + v - 13;
        if (part != WandMaterial.FINALITY || across < 0 || across >= 4) return tone;
        return WEAVE[v % WEAVE.length].charAt(across) - '0';
    }

    static int[] palette(WandMaterial material, Function<String, BufferedImage> read) {
        return switch (material) {
            case OAK -> sample(read.apply("minecraft:blocks/planks_oak"), OAK);
            case SPRUCE -> sample(read.apply("minecraft:blocks/planks_spruce"), SPRUCE);
            case BLAZE -> sample(read.apply("minecraft:items/blaze_rod"), BLAZE);
            case EMERALD -> sample(read.apply("minecraft:items/emerald"), EMERALD);
            case AMETHYST -> sample(read.apply("minecraft:items/amethyst_shard"), AMETHYST);
            case DIAMOND -> sample(read.apply("minecraft:items/diamond"), DIAMOND);
            case COPPER -> sample(read.apply("minecraft:items/copper_ingot"), COPPER);
            case IRON -> sample(read.apply("minecraft:items/iron_ingot"), IRON);
            case STAR -> sample(read.apply("minecraft:items/nether_star"), STAR);
            case VALKYRIE -> sample(read.apply("aether_legacy:items/misc/valkyrie_ingot"), VALKYRIE);
            case FIERY -> sample(read.apply("twilightforest:items/fieryIngot"), FIERY);
            case STARFIRE -> STARFIRE;
            case FINALITY -> FINALITY;
            case DEBUG_PROGRESSION -> DEBUG_PROGRESSION;
            default -> throw new IllegalArgumentException(material.id);
        };
    }

    /** Pick real texels at six light levels, so a wide flat face cannot crowd out the edge and glints. */
    private static int[] sample(BufferedImage image, int[] fallback) {
        if (image == null) return fallback;
        int[] colours = new int[256];
        int min = 255, max = 0;
        for (int y = 0; y < image.getHeight(); y++) for (int x = 0; x < image.getWidth(); x++) {
            int pixel = image.getRGB(x, y);
            if (pixel >>> 24 == 0) continue;
            int light = brightness(pixel);
            colours[light] = pixel;
            min = Math.min(min, light);
            max = Math.max(max, light);
        }
        if (min > max) return fallback;
        int[] shades = new int[6];
        for (int i = 0; i < shades.length; i++) {
            int target = min + (max - min) * i / (shades.length - 1);
            int best = min;
            for (int j = min; j <= max; j++) {
                if (colours[j] != 0 && Math.abs(j - target) < Math.abs(best - target)) best = j;
            }
            shades[i] = colours[best] & 0xffffff;
        }
        return shades;
    }

    static int brightness(int pixel) {
        return ((pixel >> 16 & 255) * 3 + (pixel >> 8 & 255) * 6 + (pixel & 255)) / 10;
    }

    private static final int[] ROD_STOPS = { 95, 130, 160, 210, 232 };
    private static final int[] SHARD_STOPS = { 75, 108, 141, 178, 224 };

    // Six shades per element, from shadow to highlight.
    private static int[] crystalPalette(SpellElement element) {
        return switch (element) {
            case MAGIC -> NEUTRAL;
            case FIRE -> new int[] { 0x820000, 0xb72110, 0xd64e2c, 0xe87c3e, 0xffd666, 0xfff2b2 };
            case ICE -> new int[] { 0x2f3d7a, 0x4b65a8, 0x749ecc, 0x94d8e8, 0xc0f9f7, 0xfcfffe };
            case LIGHTNING -> new int[] { 0x30334c, 0x4f5775, 0x6e7f99, 0x93adc1, 0xc7dbe6, 0xffffff };
            case NECROMANCY -> new int[] { 0x2d0d47, 0x4e1a6b, 0x723d89, 0xb56cb2, 0xeface0, 0xffe5f6 };
            case EARTH -> new int[] { 0x224c19, 0x257218, 0x57993b, 0x90c256, 0xd0e88b, 0xf3ffc6 };
            case SORCERY -> new int[] { 0x214f45, 0x2a6f56, 0x418c6d, 0x44c08d, 0x83d3c5, 0xe2f2e8 };
            case HEALING -> new int[] { 0x8c561d, 0xc18928, 0xdbb241, 0xfcec5f, 0xf9ffa5, 0xfffeea };
        };
    }

    // @formatter:off
    // A single spear with a short offshoot. The grand form has a taller crown and two side growths.
    private static final String[] REGULAR = {
        "......1...",
        ".....151..",
        "....15431.",
        "...144321.",
        "...153321.",
        "111143120.",
        "154123120.",
        ".14201210.",
        ".0132020..",
        "..01210...",
        "...000...."
    };

    // Digits are the foot. a-f, g-l and m-r are the three sets of facets of the neutral crystal.
    private static final String[] GRAND = {
        "......b......",
        ".....bfb.....",
        "....bfedb....",
        "....bedcb..nn",
        "...bfeccb.nrn",
        "hhhbedbcbnrqn",
        "hlkhdcbanqppn",
        ".hjibbanqpnom",
        ".gijh14nponm.",
        "..gih431nom..",
        "...g132120...",
        "....01210....",
        ".....010.....",
        "......0......"
    };
    private static final int[] NEUTRAL = {
        0x103e42, 0x1f605b, 0x337c76, 0x669a8b, 0x99e5bd, 0xd6fff2,
        0x7a3773, 0x915282, 0xad748b, 0xce98a8, 0xf7cdd0, 0xffe5f2,
        0x536629, 0xa57f38, 0xb79b5d, 0xceb988, 0xf2e9bf, 0xfffcf7,
        0x43277f, 0x654faf, 0x7d7ccc, 0xa89cdc, 0xd8d6ff, 0xf4f9ff
    };

    // @formatter:on

    static BufferedImage rod(WandMaterial part, BufferedImage blaze, int[] palette) {
        return dye(part, blaze, palette, ROD_STOPS);
    }

    static BufferedImage crystal(WandMaterial part, SpellElement colour, Function<String, BufferedImage> read) {
        int[] hues = crystalPalette(colour);
        return switch (part) {
            case SHARD -> dye(part, read.apply("crystal_shard"), hues, SHARD_STOPS);
            case CRYSTAL -> draw(REGULAR, hues);
            case GRAND -> draw(GRAND, hues);
            default -> throw new IllegalArgumentException(part.id);
        };
    }

    private static BufferedImage draw(String[] rows, int[] hues) {
        BufferedImage result = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        int left = (16 - rows[0].length()) / 2, top = (16 - rows.length) / 2;
        for (int y = 0; y < rows.length; y++) for (int x = 0; x < rows[y].length(); x++) {
            char c = rows[y].charAt(x);
            if (c == '.') continue;
            int index = c >= 'a' ? 6 + c - 'a' : c - '0';
            result.setRGB(left + x, top + y, 0xff000000 | hues[index % hues.length]);
        }
        return result;
    }

    private static BufferedImage dye(WandMaterial part, BufferedImage source, int[] hues, int[] stops) {
        int n = source.getWidth();
        BufferedImage result = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
            int pixel = source.getRGB(x, y);
            if ((pixel >>> 24) == 0) continue;
            int shade = brightness(pixel);
            int tone = 0;
            while (tone < stops.length && shade >= stops[tone]) tone++;
            tone = rodTone(part, x * 16 / n, y * 16 / n, tone);
            result.setRGB(x, y, (pixel & 0xff000000) | hues[tone]);
        }
        return result;
    }
}
