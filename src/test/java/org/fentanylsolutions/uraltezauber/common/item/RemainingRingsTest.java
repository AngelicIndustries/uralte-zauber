package org.fentanylsolutions.uraltezauber.common.item;

import static org.junit.Assert.*;

import java.awt.image.BufferedImage;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import javax.imageio.ImageIO;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.data.AnimationMetadataSection;
import net.minecraft.client.resources.data.AnimationMetadataSectionSerializer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;

import org.fentanylsolutions.uraltezauber.api.artefact.ArtefactType;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;
import org.junit.Test;

import com.google.gson.JsonParser;

public class RemainingRingsTest {

    @Test
    public void everyRemainingRingHasTextureAndIndependentLiveToggle() throws Exception {
        String[][] entries = { { "shattering", "enableRingOfShattering" },
            { "lightning_melee", "enableRingOfChaining" }, { "storm", "enableRingOfTheGatheringStorm" },
            { "seeking", "enableRingOfAttraction" }, { "hammer", "enableRingOfThalekTheAlmighty" },
            { "stormcloud", "enableLokenzensRing" }, { "soulbinding", "enableSoulwalkersRing" },
            { "leeching", "enableRingOfLeeching" }, { "necromancy_melee", "enableRingOfNecroticTouch" },
            { "mind_control", "enableRingOfThePsychic" }, { "poison", "enableSerpentineRing" },
            { "earth_melee", "enableRingOfVenomousTouch" }, { "earth_biome", "enableDryadsRing" },
            { "full_moon", "enableRingOfTheHowlingWolf" }, { "evoker", "enableEvokersRing" },
            { "extraction", "enableRingOfExtraction" }, { "mana_return", "enableRingOfThePerfectionist" },
            { "blockwrangler", "enableBlockwranglersRing" }, { "conjurer", "enableConjurersRing" },
            { "defender", "enableRingOfTheDefender" }, { "paladin", "enablePaladinsRing" },
            { "interdiction", "enableRingOfInterdiction" } };
        for (String[] entry : entries) {
            ItemArtefact ring = (ItemArtefact) ModItems.class
                .getField("RING_" + entry[0].toUpperCase(java.util.Locale.ROOT))
                .get(null);
            var flag = GameplayConfig.class.getField(entry[1]);
            boolean previous = flag.getBoolean(null);
            try {
                flag.setBoolean(null, true);
                assertEquals(ArtefactType.RING, ring.getArtefactType());
                assertTrue(ring.canEquip(new ItemStack(ring), null));
                assertEquals("item.uraltezauber.ring_" + entry[0], ring.getUnlocalizedName());
                assertLoadableRingTexture(entry[0]);
                flag.setBoolean(null, false);
                assertFalse(ring.isArtefactEnabled());
                assertFalse(ring.canEquip(new ItemStack(ring), null));
                assertTrue(ring.canUnequip(new ItemStack(ring), null));
            } finally {
                flag.setBoolean(null, previous);
            }
        }
    }

    private void assertLoadableRingTexture(String name) throws Exception {
        String path = "/assets/uraltezauber/textures/items/ring_" + name + ".png";
        var resource = getClass().getResource(path);
        assertNotNull(path, resource);
        BufferedImage image = ImageIO.read(resource);
        assertNotNull(path, image);
        AnimationMetadataSection animation = null;
        try (var metadata = getClass().getResourceAsStream(path + ".mcmeta")) {
            if (metadata != null) {
                var json = new JsonParser().parse(new InputStreamReader(metadata, StandardCharsets.UTF_8))
                    .getAsJsonObject();
                animation = new AnimationMetadataSectionSerializer().deserialize(json.get("animation"), null, null);
            }
        }
        // Exercise Minecraft's loader: a valid PNG alone is insufficient for an animation strip.
        var sprite = new TextureAtlasSprite("uraltezauber:ring_" + name) {};
        sprite.loadSprite(new BufferedImage[] { image }, animation, false);
        assertEquals(image.getWidth(), sprite.getIconWidth());
        assertEquals(image.getWidth(), sprite.getIconHeight());
    }

    @Test
    public void dryadAndConjurerScopeExcludesJunglesTaigaMinionsAndPlacedBlocks() {
        BiomeDictionary.registerBiomeType(BiomeGenBase.forest, BiomeDictionary.Type.FOREST);
        BiomeDictionary
            .registerBiomeType(BiomeGenBase.taiga, BiomeDictionary.Type.FOREST, BiomeDictionary.Type.CONIFEROUS);
        BiomeDictionary
            .registerBiomeType(BiomeGenBase.jungle, BiomeDictionary.Type.FOREST, BiomeDictionary.Type.JUNGLE);
        assertTrue(RingEffects.isForest(BiomeGenBase.forest));
        assertFalse(RingEffects.isForest(BiomeGenBase.taiga));
        assertFalse(RingEffects.isForest(BiomeGenBase.jungle));
        assertFalse(RingEffects.isForest(null));
        for (var id : new net.minecraft.util.ResourceLocation[] { SpellIds.CONJURE_SWORD, SpellIds.CONJURE_BOW,
            SpellIds.CONJURE_PICKAXE, SpellIds.CONJURE_ARMOUR, SpellIds.FLAMING_AXE, SpellIds.FROST_AXE,
            SpellIds.FLAMECATCHER }) assertTrue(RingEffects.isItemConjuration(id));
        assertFalse(RingEffects.isItemConjuration(SpellIds.SUMMON_SKELETON));
        assertFalse(RingEffects.isItemConjuration(SpellIds.CONJURE_BLOCK));
    }
}
