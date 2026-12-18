package industries.angelic.uraltezauber.client.render;

import static org.junit.Assert.assertEquals;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.IntBuffer;
import java.util.HashSet;
import java.util.Set;

import javax.imageio.ImageIO;

import org.junit.Test;

import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.api.spell.SpellTier;
import industries.angelic.uraltezauber.common.wand.WandMaterial;
import industries.angelic.uraltezauber.common.wand.WandParts;

public class WandArtworkTest {

    private static BufferedImage load(String name) {
        return load("uraltezauber", "textures/items/" + name + ".png");
    }

    private static BufferedImage load(String domain, String path) {
        try (InputStream input = WandArtworkTest.class.getResourceAsStream("/assets/" + domain + "/" + path)) {
            return input == null ? null : ImageIO.read(input);
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    @Test
    public void allCombinationsKeepTheCrystalAndSilhouette() {
        WandArtwork art = new WandArtwork(WandArtworkTest::load);
        Set<IntBuffer> unique = new HashSet<>();
        for (SpellTier grade : SpellTier.values()) for (SpellElement colour : SpellElement.values()) {
            String name = WandArtwork.source(grade, colour);
            BufferedImage original = load(name);
            BufferedImage mask = load(name + "_mask");
            if (mask == null) mask = load("wand_novice_crystal_mask");
            for (WandMaterial rod : WandMaterial.values()) {
                if (rod.slot != 1) continue;
                for (WandMaterial cap : WandMaterial.values()) {
                    if (cap.slot != 0) continue;
                    BufferedImage face = art.wand(new WandParts(colour, WandMaterial.grade(grade), rod, cap));
                    for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                        assertEquals(original.getRGB(x, y) >>> 24, face.getRGB(x, y) >>> 24);
                        if (mask.getRGB(x, y) >>> 24 != 0) {
                            assertEquals(
                                original.getRGB(x, y) >>> 24 == 0 ? 0 : original.getRGB(x, y),
                                face.getRGB(x, y));
                        } else if (rod == WandMaterial.DEBUG_PROGRESSION && !onPommel(x, y)) {
                            assertEquals(0, face.getRGB(x, y) & 0xffffff);
                        }
                    }
                    unique.add(IntBuffer.wrap(face.getRGB(0, 0, 16, 16, null, 0, 16)));
                }
            }
        }
        assertEquals(4 * 8 * 10 * 5, unique.size());
    }

    private static boolean onPommel(int x, int y) {
        return x < 4 && y >= 12 && !(x == 3 && y == 12);
    }

    @Test
    public void materialTexturesColourBothLoosePartsAndEveryJoint() {
        BufferedImage emerald = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        emerald.setRGB(0, 0, 0xff03a064);
        BufferedImage iron = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        iron.setRGB(0, 0, 0xffaeaeb0);
        WandArtwork art = new WandArtwork((domain, path) -> switch (path) {
            case "textures/items/emerald.png" -> emerald;
            case "textures/items/iron_ingot.png" -> iron;
            case "textures/items/blaze_rod.png" -> load("crystal_shard");
            default -> load(domain, path);
        });
        for (WandMaterial part : new WandMaterial[] { WandMaterial.EMERALD, WandMaterial.IRON }) {
            BufferedImage icon = art.icon(part, SpellElement.MAGIC);
            int colour = (part == WandMaterial.IRON ? iron : emerald).getRGB(0, 0);
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                int pixel = icon.getRGB(x, y);
                if (pixel >>> 24 != 0) assertEquals(colour, pixel);
            }
        }
        BufferedImage wand = art
            .wand(new WandParts(SpellElement.MAGIC, WandMaterial.GRAND, WandMaterial.EMERALD, WandMaterial.IRON));
        assertEquals(iron.getRGB(0, 0), wand.getRGB(2, 13));
        assertEquals(emerald.getRGB(0, 0), wand.getRGB(3, 12));
        assertEquals(emerald.getRGB(0, 0), wand.getRGB(5, 11));
        assertEquals(emerald.getRGB(0, 0), wand.getRGB(9, 6));
        assertEquals(emerald.getRGB(0, 0), wand.getRGB(6, 4));
    }

    @Test
    public void loosePartsUseTheirOwnSilhouettes() {
        WandArtwork art = new WandArtwork(WandArtworkTest::load);
        BufferedImage shard = load("crystal_shard");
        for (SpellElement colour : SpellElement.values()) {
            if (colour == SpellElement.MAGIC) continue;
            BufferedImage dyed = art.icon(WandMaterial.SHARD, colour);
            for (int y = 0; y < 16; y++)
                for (int x = 0; x < 16; x++) assertEquals(shard.getRGB(x, y) >>> 24, dyed.getRGB(x, y) >>> 24);
        }
        for (WandMaterial part : WandMaterial.values()) {
            if (part.slot == 0) {
                BufferedImage pommel = art.icon(part, SpellElement.MAGIC);
                BufferedImage novice = load("wand_novice");
                int area = 0;
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                    boolean onCap = x >= 6 && x <= 9 && y >= 6 && y <= 9 && !(x == 9 && y == 6);
                    int source = onCap ? novice.getRGB(x - 6, y + 6) : 0;
                    int pixel = pommel.getRGB(x, y);
                    assertEquals(source >>> 24, pixel >>> 24);
                    if (part == WandMaterial.GOLD && source >>> 24 != 0) assertEquals(source, pixel);
                    if (pixel >>> 24 != 0) area++;
                }
                assertEquals(13, area);
            } else if (part.slot == 1 && part != WandMaterial.BLAZE) {
                WandArtwork custom = new WandArtwork(
                    (domain, path) -> path.equals("textures/items/blaze_rod.png") ? shard : load(domain, path));
                BufferedImage rod = custom.icon(part, SpellElement.MAGIC);
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                    assertEquals(shard.getRGB(x, y) >>> 24, rod.getRGB(x, y) >>> 24);
                    if (part == WandMaterial.DEBUG_PROGRESSION) assertEquals(0, rod.getRGB(x, y) & 0xffffff);
                }
            }
        }
    }
}
