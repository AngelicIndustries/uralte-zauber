package industries.angelic.uraltezauber.client.render;

import java.awt.image.BufferedImage;
import java.util.function.Function;

import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.common.wand.WandMaterial;

/** Loose components have their own inventory-scale silhouettes. Rows run from dark edges to bright facets. */
final class WandPartArtwork {

    private WandPartArtwork() {}

    private static final int[] GOLD = { 0x752802, 0xb26411, 0xdc9613, 0xe9b115, 0xfdf55f, 0xfffde0 };
    private static final int[] COPPER = { 0x63291d, 0x973f22, 0xc86134, 0xe38554, 0xffb97f, 0xffefd6 };
    private static final int[] IRON = { 0x38414d, 0x656976, 0x888e99, 0xb2bac1, 0xd9dee2, 0xffffff };
    private static final int[] OAK = { 0x39220d, 0x63401b, 0x92602b, 0xab7534, 0xca9852, 0xe1bc75 };
    private static final int[] SPRUCE = { 0x281613, 0x47251c, 0x633720, 0x7d472a, 0x986137, 0xb6814e };
    private static final int[] BLAZE = { 0x953300, 0xae3c00, 0xb9931c, 0xffc100, 0xfff32d, 0xfff87e };
    private static final int[] EMERALD = { 0x08412c, 0x08703d, 0x13ab5e, 0x28ce70, 0x73f49f, 0xd6ffdd };
    private static final int[] AMETHYST = { 0x382060, 0x61358f, 0x8651be, 0xb080e5, 0xdba5ff, 0xffedff };
    private static final int[] DIAMOND = { 0x074753, 0x0c788a, 0x20b8be, 0x5ce1dd, 0xa1fffa, 0xf4ffff };

    static int[] palette(WandMaterial material) {
        return switch (material) {
            case GOLD -> GOLD;
            case COPPER -> COPPER;
            case IRON -> IRON;
            case OAK -> OAK;
            case SPRUCE -> SPRUCE;
            case BLAZE -> BLAZE;
            case EMERALD -> EMERALD;
            case AMETHYST -> AMETHYST;
            case DIAMOND -> DIAMOND;
            default -> throw new IllegalArgumentException(material.id);
        };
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

    static BufferedImage icon(WandMaterial part, SpellElement colour, Function<String, BufferedImage> read) {
        if (part.slot == 0) return WandArtwork.pommel(read.apply("wand_novice"), part);
        if (part.slot == 1) return dye(read.apply("minecraft:blaze_rod"), palette(part), ROD_STOPS);
        int[] hues = crystalPalette(colour);
        return switch (part) {
            case SHARD -> dye(read.apply("crystal_shard"), hues, SHARD_STOPS);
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

    private static BufferedImage dye(BufferedImage source, int[] hues, int[] stops) {
        int n = source.getWidth();
        BufferedImage result = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
            int pixel = source.getRGB(x, y);
            if ((pixel >>> 24) == 0) continue;
            int shade = ((pixel >> 16 & 255) * 3 + (pixel >> 8 & 255) * 6 + (pixel & 255)) / 10;
            int tone = 0;
            while (tone < stops.length && shade >= stops[tone]) tone++;
            result.setRGB(x, y, (pixel & 0xff000000) | hues[tone]);
        }
        return result;
    }
}
