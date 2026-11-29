package industries.angelic.uraltezauber.common.compat.etfuturum;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import java.util.HashSet;
import java.util.Set;

import org.junit.Test;

public class EtFuturumAssetsTest {

    @Test
    public void selectsModernNamespaceOnlyWhenEtFuturumIsLoaded() {
        assertEquals(
            "minecraft_1.21.10:entity.evoker.cast_spell",
            EtFuturumAssets.selectSound(true, EtFuturumAssets.EVOKER_CAST_SPELL, "uraltezauber:fallback"));
        assertEquals(
            "uraltezauber:fallback",
            EtFuturumAssets.selectSound(false, EtFuturumAssets.EVOKER_CAST_SPELL, "uraltezauber:fallback"));
    }

    @Test
    public void exposesEveryPost1710EventUsedByOfficialSpellAudio() {
        assertEquals("minecraft_1.21.10:entity.ender_eye.death", modern(EtFuturumAssets.ENDER_EYE_DEATH));
        assertEquals(
            "minecraft_1.21.10:entity.illusioner.prepare_blindness",
            modern(EtFuturumAssets.ILLUSIONER_PREPARE_BLINDNESS));
        assertEquals("minecraft_1.21.10:entity.evoker.prepare_attack", modern(EtFuturumAssets.EVOKER_PREPARE_ATTACK));
        assertEquals("minecraft_1.21.10:entity.elder_guardian.curse", modern(EtFuturumAssets.ELDER_GUARDIAN_CURSE));
        assertEquals("minecraft_1.21.10:item.elytra.flying", modern(EtFuturumAssets.ELYTRA_FLYING));
        assertEquals("minecraft_1.21.10:entity.guardian.attack", modern(EtFuturumAssets.GUARDIAN_ATTACK));
        assertEquals("minecraft_1.21.10:entity.evoker.cast_spell", modern(EtFuturumAssets.EVOKER_CAST_SPELL));
        assertEquals(
            "minecraft_1.21.10:entity.illusioner.prepare_mirror",
            modern(EtFuturumAssets.ILLUSIONER_PREPARE_MIRROR));
        assertEquals("minecraft_1.21.10:entity.elder_guardian.death", modern(EtFuturumAssets.ELDER_GUARDIAN_DEATH));
        assertEquals("minecraft_1.21.10:block.furnace.fire_crackle", modern(EtFuturumAssets.FURNACE_FIRE_CRACKLE));
        assertEquals("minecraft_1.21.10:entity.elder_guardian.ambient", modern(EtFuturumAssets.ELDER_GUARDIAN_AMBIENT));
        assertEquals("minecraft_1.21.10:entity.shulker.shoot", modern(EtFuturumAssets.SHULKER_SHOOT));
        assertEquals("minecraft_1.21.10:entity.evoker.prepare_summon", modern(EtFuturumAssets.EVOKER_PREPARE_SUMMON));
        assertEquals("minecraft_1.21.10:entity.evoker.prepare_wololo", modern(EtFuturumAssets.EVOKER_PREPARE_WOLOLO));
        assertEquals("minecraft_1.21.10:block.ender_chest.open", modern(EtFuturumAssets.ENDER_CHEST_OPEN));
        assertEquals("minecraft_1.21.10:entity.firework_rocket.blast", modern(EtFuturumAssets.FIREWORK_ROCKET_BLAST));
    }

    @Test
    public void requestsEveryAuditedSoundEventExactlyOnce() {
        String[] events = EtFuturumAssets.spellSoundEvents();
        Set<String> unique = new HashSet<>();
        for (String event : events) {
            unique.add(event);
        }
        assertEquals(21, events.length);
        org.junit.Assert.assertTrue(unique.contains("entity.evoker_fangs.attack"));
        assertEquals(events.length, unique.size());
    }

    @Test
    public void sharesEtFuturumsCategoriesForTheEventsItRequestsToo() {
        assertEquals("block", EtFuturumAssetDirectorCompat.category(EtFuturumAssets.FURNACE_FIRE_CRACKLE));
        assertEquals("block", EtFuturumAssetDirectorCompat.category(EtFuturumAssets.ENDER_CHEST_OPEN));
        assertEquals("hostile", EtFuturumAssetDirectorCompat.category(EtFuturumAssets.SHULKER_SHOOT));
        assertEquals("neutral", EtFuturumAssetDirectorCompat.category(EtFuturumAssets.ENDER_EYE_DEATH));
        assertEquals("player", EtFuturumAssetDirectorCompat.category(EtFuturumAssets.ELYTRA_FLYING));
        assertEquals("player", EtFuturumAssetDirectorCompat.category(EtFuturumAssets.EVOKER_CAST_SPELL));
    }

    @Test
    public void rejectsMissingSoundNames() {
        assertThrows(
            IllegalArgumentException.class,
            () -> EtFuturumAssets.selectSound(true, "", "uraltezauber:fallback"));
        assertThrows(
            IllegalArgumentException.class,
            () -> EtFuturumAssets.selectSound(true, EtFuturumAssets.EVOKER_CAST_SPELL, ""));
    }

    private static String modern(String path) {
        return EtFuturumAssets.selectSound(true, path, "uraltezauber:fallback");
    }
}
