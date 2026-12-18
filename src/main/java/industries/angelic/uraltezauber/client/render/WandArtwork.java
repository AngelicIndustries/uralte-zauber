package industries.angelic.uraltezauber.client.render;

import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.api.spell.SpellTier;
import industries.angelic.uraltezauber.common.wand.WandMaterial;
import industries.angelic.uraltezauber.common.wand.WandParts;

/**
 * The original tier sprites share a short grip and a thirteen-pixel end cap. Leave the entire head,
 * its setting and the tier-specific metalwork in place, including the pixels under the glow mask.
 */
final class WandArtwork {

    private final Function<String, BufferedImage> read;
    private final Map<String, BufferedImage> sources = new HashMap<>();

    WandArtwork(Function<String, BufferedImage> read) {
        this.read = read;
    }

    static String source(SpellTier tier, SpellElement element) {
        return "wand_" + tier.getSerializedName()
            + (element == SpellElement.MAGIC ? "" : "_" + element.getSerializedName());
    }

    // Coordinates in the 16 by 16 template. In particular, (3,12) belongs to the socket.
    private static final String[] CAP = { ".11.", "1540", "1320", "000." };

    private static int capShade(int u, int v) {
        return v >= 12 && u < 4 ? CAP[v - 12].charAt(u) - '0' : -1;
    }

    /** Centre the novice wand's end cap at its native resolution, excluding the shaft and socket. */
    static BufferedImage pommel(BufferedImage novice, WandMaterial metal) {
        int size = novice.getWidth();
        BufferedImage result = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        int[] palette = WandPartArtwork.palette(metal);
        int offset = 6 * size / 16;
        for (int y = 12 * size / 16; y < size; y++) for (int x = 0; x < size / 4; x++) {
            int shade = capShade(x * 16 / size, y * 16 / size);
            if (shade < 0) continue;
            int pixel = novice.getRGB(x, y);
            if (metal != WandMaterial.GOLD) pixel = (pixel & 0xff000000) | palette[shade];
            result.setRGB(x + offset, y - offset, pixel);
        }
        return result;
    }

    BufferedImage wand(WandParts parts) {
        BufferedImage base = sources.computeIfAbsent(source(parts.crystal().tier, parts.element()), read);
        int size = base.getWidth();
        BufferedImage result = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        int[] cap = WandPartArtwork.palette(parts.pommel());
        int[] shaft = WandPartArtwork.palette(parts.core());
        for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) {
            int u = x * 16 / size, v = y * 16 / size;
            int pixel = base.getRGB(x, y);
            if ((pixel >>> 24) == 0) continue;
            int shade = capShade(u, v);
            if (shade >= 0) pixel = 0xff000000 | cap[shade];
            else if (v >= 7 && v <= 10 && u + v >= 14 && u + v <= 16) {
                int tone = switch (u + v) {
                    case 14 -> 1;
                    case 15 -> (v & 1) == 0 ? 4 : 3;
                    default -> 0;
                };
                pixel = 0xff000000 | shaft[WandPartArtwork.rodTone(parts.core(), u, v, tone)];
            }
            result.setRGB(x, y, pixel);
        }
        return result;
    }
}
