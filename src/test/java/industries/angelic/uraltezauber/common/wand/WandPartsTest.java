package industries.angelic.uraltezauber.common.wand;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import industries.angelic.uraltezauber.api.spell.SpellElement;

public class WandPartsTest {

    private static WandParts basic(WandMaterial grade) {
        return new WandParts(SpellElement.MAGIC, grade, WandMaterial.OAK, WandMaterial.GOLD);
    }

    @Test
    public void ordinaryBuildsReachTheNextGradeButCannotSkipOne() {
        WandParts first = WandParts.starter(SpellElement.MAGIC);
        WandParts second = basic(WandMaterial.CRYSTAL);
        WandParts third = basic(WandMaterial.GRAND);
        WandParts fourth = basic(WandMaterial.PRISMATIC);
        assertTrue(second.mana() <= 100 && second.flux() <= 10);
        assertTrue(second.mana() < third.mana() && third.mana() < fourth.mana() && fourth.mana() <= 3000);
        assertTrue(first.conductivity() >= second.flux());
        assertTrue(second.conductivity() >= third.flux());
        assertTrue(third.conductivity() >= fourth.flux());
        assertTrue(first.conductivity() < 16 && second.conductivity() >= 16);
        for (WandMaterial rod : WandMaterial.values()) if (rod.slot == 1 && rod != WandMaterial.DEBUG_PROGRESSION)
            for (WandMaterial cap : WandMaterial.values()) if (cap.slot == 0) {
                WandParts small = new WandParts(SpellElement.MAGIC, WandMaterial.SHARD, rod, cap);
                WandParts medium = new WandParts(SpellElement.MAGIC, WandMaterial.CRYSTAL, rod, cap);
                if (small.flux() <= first.conductivity()) assertTrue(small.conductivity() < third.flux());
                assertTrue(medium.conductivity() < fourth.flux());
            }
    }

    @Test
    public void prismaticUpgradesNeedAFullWandAndCanCarryTheSixthSmite() {
        var rare = new WandParts(SpellElement.MAGIC, WandMaterial.PRISMATIC, WandMaterial.STARFIRE, WandMaterial.STAR);
        assertTrue(rare.flux() > basic(WandMaterial.GRAND).conductivity());
        assertTrue(rare.flux() <= basic(WandMaterial.PRISMATIC).conductivity());
        assertTrue(rare.mana() < 3000);
        assertEquals(615, rare.conductivity(), .001);
        assertTrue(rare.conductivity() >= 160 * Math.pow(1.25, 6));
    }

    @Test
    public void previousPackFilesKeepTheirTuningAndInheritNewParts() {
        var old = new JsonParser().parse(WandMaterial.snapshot())
            .getAsJsonObject();
        for (var material : WandMaterial.values()) if (material.stats().prismaticBonus > 0) old.remove(material.id);
        old.remove(WandMaterial.DEBUG_PROGRESSION.id);
        old.getAsJsonObject("diamond")
            .addProperty("conductivity", 23);
        try {
            WandMaterial.remote(old.toString());
            assertEquals(23, WandMaterial.DIAMOND.stats().conductivity, .001);
            assertEquals(42, WandMaterial.DEBUG_PROGRESSION.stats().conductivity, .001);
            assertEquals(200, WandMaterial.FINALITY.stats().prismaticBonus, .001);
        } finally {
            WandMaterial.remote(null);
        }
    }

    @Test
    public void remoteStatsAffectBothCostAndCastingAndResetOnDisconnect() {
        WandParts wand = basic(WandMaterial.CRYSTAL);
        int mana = wand.mana();
        double conductivity = wand.conductivity(), risk = wand.misfireMultiplier();
        String snapshot = WandMaterial.snapshot();
        JsonObject data = new JsonParser().parse(snapshot)
            .getAsJsonObject();
        JsonObject oak = data.getAsJsonObject("oak");
        oak.addProperty("flux", 8);
        oak.addProperty("mana", 15);
        oak.addProperty("conductivity", 7);
        oak.addProperty("stability", 20);
        try {
            WandMaterial.remote(data.toString());
            assertEquals(8, wand.flux());
            assertEquals(mana + 3, wand.mana());
            assertEquals(conductivity + 5, wand.conductivity(), .0001);
            assertEquals(risk - .2, wand.misfireMultiplier(), .0001);
            assertEquals(snapshot, WandMaterial.snapshot());
        } finally {
            WandMaterial.remote(null);
        }
        assertEquals(mana, wand.mana());
    }
}
