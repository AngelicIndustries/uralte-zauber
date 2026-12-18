package industries.angelic.uraltezauber.client.render;

import static org.junit.Assert.assertEquals;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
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
        try (InputStream input = WandArtworkTest.class
            .getResourceAsStream("/assets/uraltezauber/textures/items/" + name + ".png")) {
            return ImageIO.read(input);
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    @Test
    public void allCombinationsKeepTheOriginalHeadAndSetting() {
        WandArtwork art = new WandArtwork(WandArtworkTest::load);
        Set<Integer> unique = new HashSet<>();
        for (SpellTier grade : SpellTier.values()) for (SpellElement colour : SpellElement.values()) {
            BufferedImage original = load(WandArtwork.source(grade, colour));
            for (WandMaterial rod : WandMaterial.values()) {
                if (rod.slot != 1) continue;
                for (WandMaterial cap : WandMaterial.values()) {
                    if (cap.slot != 0) continue;
                    BufferedImage face = art.wand(new WandParts(colour, WandMaterial.grade(grade), rod, cap));
                    for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                        assertEquals(original.getRGB(x, y) >>> 24, face.getRGB(x, y) >>> 24);
                        if (x >= 10 || y < 7 || x == 3 && y == 12) {
                            assertEquals(
                                original.getRGB(x, y) >>> 24 == 0 ? 0 : original.getRGB(x, y),
                                face.getRGB(x, y));
                        }
                    }
                    unique.add(java.util.Arrays.hashCode(face.getRGB(0, 0, 16, 16, null, 0, 16)));
                }
            }
        }
        assertEquals(4 * 8 * 9 * 5, unique.size());
    }

    @Test
    public void loosePartsUseTheirOwnSilhouettes() {
        BufferedImage shard = load("crystal_shard");
        for (SpellElement colour : SpellElement.values()) {
            if (colour == SpellElement.MAGIC) continue;
            BufferedImage dyed = WandPartArtwork.icon(WandMaterial.SHARD, colour, WandArtworkTest::load);
            for (int y = 0; y < 16; y++)
                for (int x = 0; x < 16; x++) assertEquals(shard.getRGB(x, y) >>> 24, dyed.getRGB(x, y) >>> 24);
        }
        for (WandMaterial part : WandMaterial.values()) {
            if (part.slot == 0) {
                BufferedImage pommel = WandPartArtwork.icon(part, SpellElement.MAGIC, WandArtworkTest::load);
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
                BufferedImage rod = WandPartArtwork.icon(part, SpellElement.MAGIC, path -> {
                    assertEquals("minecraft:blaze_rod", path);
                    return shard;
                });
                for (int y = 0; y < 16; y++)
                    for (int x = 0; x < 16; x++) assertEquals(shard.getRGB(x, y) >>> 24, rod.getRGB(x, y) >>> 24);
            }
        }
    }
}
