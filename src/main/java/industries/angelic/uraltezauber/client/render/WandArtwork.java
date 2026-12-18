package industries.angelic.uraltezauber.client.render;

import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiFunction;

import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.api.spell.SpellTier;
import industries.angelic.uraltezauber.common.wand.WandMaterial;
import industries.angelic.uraltezauber.common.wand.WandParts;

/** One set of templates and material colours per atlas stitch, shared by loose parts and finished wands. */
final class WandArtwork {

    private final BiFunction<String, String, BufferedImage> read;
    private final Map<String, BufferedImage> sources = new HashMap<>();
    private final Map<String, int[]> rods = new HashMap<>();
    private final Map<WandMaterial, int[]> palettes = new EnumMap<>(WandMaterial.class);

    WandArtwork(BiFunction<String, String, BufferedImage> read) {
        this.read = read;
    }

    static String source(SpellTier tier, SpellElement element) {
        return "wand_" + tier.getSerializedName()
            + (element == SpellElement.MAGIC ? "" : "_" + element.getSerializedName());
    }

    private BufferedImage texture(String name) {
        if (!sources.containsKey(name)) {
            int colon = name.indexOf(':');
            String domain = colon < 0 ? "uraltezauber" : name.substring(0, colon);
            String path = colon < 0 ? "items/" + name : name.substring(colon + 1);
            sources.put(name, read.apply(domain, "textures/" + path + ".png"));
        }
        return sources.get(name);
    }

    private int[] palette(WandMaterial material) {
        return palettes.computeIfAbsent(material, part -> {
            if (part != WandMaterial.GOLD) return WandPartArtwork.palette(part, this::texture);
            // Gold is the actual end cap cut from the novice wand, including resource-pack replacements.
            BufferedImage novice = texture("wand_novice");
            int[] gold = new int[6];
            int size = novice.getWidth();
            for (int y = 12; y < 16; y++) for (int x = 0; x < 4; x++) {
                int shade = capShade(x, y);
                if (shade >= 0) gold[shade] = novice.getRGB(x * size / 16, y * size / 16) & 0xffffff;
            }
            return gold;
        });
    }

    BufferedImage icon(WandMaterial part, SpellElement element) {
        if (part.slot == 0) return pommel(texture("wand_novice"), part);
        if (part.slot == 1) return WandPartArtwork.rod(part, texture("minecraft:items/blaze_rod"), palette(part));
        return WandPartArtwork.crystal(part, element, this::texture);
    }

    // Coordinates in the 16 by 16 template. In particular, (3,12) belongs to the rod.
    private static final String[] CAP = { ".11.", "1540", "1320", "000." };

    private static int capShade(int u, int v) {
        return v >= 12 && u < 4 ? CAP[v - 12].charAt(u) - '0' : -1;
    }

    /** Centre the novice wand's end cap at its native resolution, excluding the shaft and socket. */
    private BufferedImage pommel(BufferedImage novice, WandMaterial metal) {
        int size = novice.getWidth();
        BufferedImage result = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        int[] shades = palette(metal);
        int offset = 6 * size / 16;
        for (int y = 12 * size / 16; y < size; y++) for (int x = 0; x < size / 4; x++) {
            int shade = capShade(x * 16 / size, y * 16 / size);
            if (shade < 0) continue;
            int pixel = novice.getRGB(x, y);
            if (metal != WandMaterial.GOLD) pixel = (pixel & 0xff000000) | shades[shade];
            result.setRGB(x + offset, y - offset, pixel);
        }
        return result;
    }

    /** Keep the tier's carved branches and bevels, but take their colours from the rod. */
    private int[] rodShades(String name) {
        BufferedImage base = texture(name);
        // Use the glow's boundary, including the shared mask for the neutral and early earth wands.
        BufferedImage mask = texture(name + "_mask");
        if (mask == null) mask = texture("wand_novice_crystal_mask");
        int size = base.getWidth();
        int[] tones = new int[size * size];
        int[] levels = new int[256];
        for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) {
            int u = x * 16 / size, v = y * 16 / size;
            int pixel = base.getRGB(x, y);
            int i = y * size + x;
            boolean crystal = mask.getRGB(x * mask.getWidth() / size, y * mask.getHeight() / size) >>> 24 != 0;
            if (pixel >>> 24 == 0 || crystal || capShade(u, v) >= 0) {
                tones[i] = -1;
                continue;
            }
            int light = WandPartArtwork.brightness(pixel);
            levels[light] = 1;
            tones[i] = light;
        }
        // Rank shades so isolated glints (notably on the master necromancy wand) cannot flatten the carving.
        int count = 0;
        for (int i = 0; i < levels.length; i++) if (levels[i] != 0) levels[i] = count++;
        for (int i = 0; i < tones.length; i++) {
            if (tones[i] < 0) continue;
            int u = i % size * 16 / size, v = i / size * 16 / size;
            // A continuous highlight along the spine where the original handle wrap used to be.
            if (v >= 7 && v <= 12 && u + v == 15) tones[i] = (v & 1) == 0 ? 4 : 3;
            else tones[i] = Math.round(3F * levels[tones[i]] / Math.max(1, count - 1));
        }
        return tones;
    }

    BufferedImage wand(WandParts parts) {
        String name = source(parts.crystal().tier, parts.element());
        BufferedImage base = texture(name);
        int[] tones = rods.computeIfAbsent(name, this::rodShades);
        int size = base.getWidth();
        BufferedImage result = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        int[] cap = palette(parts.pommel());
        int[] shaft = palette(parts.core());
        for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) {
            int u = x * 16 / size, v = y * 16 / size;
            int pixel = base.getRGB(x, y);
            int alpha = pixel & 0xff000000;
            if (alpha == 0) continue;
            int shade = capShade(u, v);
            int tone = tones[y * size + x];
            if (shade >= 0) pixel = alpha | cap[shade];
            else if (tone >= 0) pixel = alpha | shaft[WandPartArtwork.rodTone(parts.core(), u, v, tone)];
            result.setRGB(x, y, pixel);
        }
        return result;
    }
}
