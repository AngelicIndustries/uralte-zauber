package org.fentanylsolutions.uraltezauber.common.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.Constants.NBT;

import org.fentanylsolutions.uraltezauber.api.spell.SpellAvailability;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.api.spell.SpellSnapshot;
import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.api.spell.SpellType;
import org.fentanylsolutions.uraltezauber.api.spell.property.SpellProperties;
import org.fentanylsolutions.uraltezauber.api.transportation.TransportationDestination;
import org.fentanylsolutions.uraltezauber.common.clairvoyance.ClairvoyanceTarget;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.junit.Test;

public class PlayerSpellDataTest {

    private static final ResourceLocation FIRST = id("first");
    private static final ResourceLocation SECOND = id("second");

    @Test
    public void loadPrunesUnknownMalformedAndObsoleteEntries() {
        SpellSnapshot snapshot = snapshot(10);
        UUID ally = UUID.fromString("e02d513e-bfd4-4b0d-a4d7-36e4d81ec821");
        NBTTagCompound input = new NBTTagCompound();
        input.setInteger("version", PlayerSpellData.DATA_VERSION);
        input.setTag("discovered", stringList(FIRST.toString(), "other:missing", FIRST.toString(), "Bad ID"));
        input.setTag("allies", allies(ally, new UUID(0, 0)));
        input.setTag("cooldowns", cooldowns(FIRST, 4, SECOND, -2, id("missing"), 10));
        input.setTag(
            "recent",
            recentCasts(
                id("spell_9"),
                9L,
                id("spell_8"),
                8L,
                id("spell_7"),
                7L,
                id("spell_6"),
                6L,
                id("spell_5"),
                5L,
                id("spell_4"),
                4L,
                id("spell_3"),
                3L));
        input.setString("activeSpell", SECOND.toString());
        input.setInteger("activeTicks", 7);

        PlayerSpellData data = new PlayerSpellData();
        data.readSyncData(input, snapshot);

        assertEquals(
            2,
            data.getDiscoveredSpells()
                .size());
        assertTrue(data.isDiscovered(SpellIds.MAGIC_MISSILE));
        assertTrue(data.isDiscovered(FIRST));
        assertEquals(
            1,
            data.getAllies()
                .size());
        assertTrue(data.isAllied(ally));
        assertFalse(
            data.writeSyncData()
                .hasKey("cooldowns"));
        assertEquals(
            PlayerSpellData.RECENT_SPELL_LIMIT,
            data.getRecentSpells()
                .size());
        assertEquals(SECOND, data.getActiveSpell());
        assertEquals(7, data.getActiveTicks());
    }

    @Test
    public void persistentPayloadIsSparseAndExcludesTransientCastingState() {
        PlayerSpellData empty = new PlayerSpellData();
        NBTTagCompound emptyTag = empty.writePersistentData();
        assertEquals(
            1,
            emptyTag.func_150296_c()
                .size());
        assertEquals(PlayerSpellData.DATA_VERSION, emptyTag.getInteger("version"));

        PlayerSpellData populated = new PlayerSpellData();
        NBTTagCompound sync = new NBTTagCompound();
        sync.setInteger("version", PlayerSpellData.DATA_VERSION);
        sync.setTag("discovered", stringList(FIRST.toString()));
        sync.setString("activeSpell", SECOND.toString());
        sync.setInteger("activeTicks", 3);
        sync.setInteger("scrollCooldown", 9);
        populated.readSyncData(sync, snapshot(2));

        NBTTagCompound persistent = populated.writePersistentData();
        assertTrue(persistent.hasKey("discovered", NBT.TAG_LIST));
        assertFalse(persistent.hasKey("activeSpell"));
        assertFalse(persistent.hasKey("activeTicks"));
        assertFalse(persistent.hasKey("scrollCooldown"));
        assertEquals(9, populated.getScrollCooldown());
    }

    @Test
    public void activeShieldReferenceIsTransientAndConditionallyCleared() {
        PlayerSpellData data = new PlayerSpellData();

        assertEquals(-1, data.getActiveShieldId());
        data.setActiveShieldId(42);
        assertEquals(42, data.getActiveShieldId());
        data.clearActiveShieldId(41);
        assertEquals(42, data.getActiveShieldId());
        data.clearActiveShieldId(42);
        assertEquals(-1, data.getActiveShieldId());

        data.setActiveShieldId(73);
        data.clearTransientState();
        assertEquals(-1, data.getActiveShieldId());
        assertFalse(
            data.writePersistentData()
                .hasKey("activeShield"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void activeShieldRejectsInvalidEntityIds() {
        new PlayerSpellData().setActiveShieldId(0);
    }

    @Test
    public void activeSpiritWolfIsOneSparseConditionalReference() {
        UUID firstWolf = UUID.fromString("b7802eb8-4a88-481e-9fb2-75924c2bb0be");
        UUID otherWolf = UUID.fromString("233821da-a8d8-4a7a-9247-04200a36dcdf");
        PlayerSpellData original = new PlayerSpellData();

        assertNull(original.getActiveSpiritWolfId());
        assertTrue(original.setActiveSpiritWolfId(firstWolf));
        assertFalse(original.setActiveSpiritWolfId(firstWolf));
        assertFalse(original.clearActiveSpiritWolfId(otherWolf));

        NBTTagCompound persisted = original.writePersistentData();
        assertTrue(persisted.hasKey("activeSpiritWolf", NBT.TAG_COMPOUND));

        PlayerSpellData decoded = new PlayerSpellData();
        decoded.readPersistentData(persisted, snapshot(2));
        assertEquals(firstWolf, decoded.getActiveSpiritWolfId());
        assertTrue(decoded.clearActiveSpiritWolfId(firstWolf));
        assertNull(decoded.getActiveSpiritWolfId());
        assertFalse(
            decoded.writePersistentData()
                .hasKey("activeSpiritWolf"));
    }

    @Test
    public void activeSpiritHorseIsOneSparseConditionalReference() {
        UUID firstHorse = UUID.fromString("c13d41ca-2ee2-445d-bf80-1e7081de1105");
        UUID otherHorse = UUID.fromString("b4927754-da70-4464-9ba2-12de127e1663");
        PlayerSpellData original = new PlayerSpellData();

        assertNull(original.getActiveSpiritHorseId());
        assertTrue(original.setActiveSpiritHorseId(firstHorse));
        assertFalse(original.setActiveSpiritHorseId(firstHorse));
        assertFalse(original.clearActiveSpiritHorseId(otherHorse));

        NBTTagCompound persisted = original.writePersistentData();
        assertTrue(persisted.hasKey("activeSpiritHorse", NBT.TAG_COMPOUND));

        PlayerSpellData decoded = new PlayerSpellData();
        decoded.readPersistentData(persisted, snapshot(2));
        assertEquals(firstHorse, decoded.getActiveSpiritHorseId());
        assertTrue(decoded.clearActiveSpiritHorseId(firstHorse));
        assertNull(decoded.getActiveSpiritHorseId());
        assertFalse(
            decoded.writePersistentData()
                .hasKey("activeSpiritHorse"));

        persisted.setInteger("version", 6);
        PlayerSpellData versionSix = new PlayerSpellData();
        versionSix.readPersistentData(persisted, snapshot(2));
        assertNull(versionSix.getActiveSpiritHorseId());
    }

    @Test
    public void versionThreeTransportationDataSurvivesSpiritWolfMigration() {
        NBTTagCompound input = new NBTTagCompound();
        input.setInteger("version", 3);
        NBTTagCompound destination = new NBTTagCompound();
        destination.setInteger("dimension", 7);
        destination.setInteger("x", 12);
        destination.setInteger("y", 64);
        destination.setInteger("z", -18);
        NBTTagList destinations = new NBTTagList();
        destinations.appendTag(destination);
        input.setTag("transportationDestinations", destinations);

        PlayerSpellData data = new PlayerSpellData();
        data.readPersistentData(input, snapshot(2));

        assertEquals(
            Collections.singletonList(new TransportationDestination(7, 12, 64, -18)),
            data.getTransportationDestinations());
        assertNull(data.getActiveSpiritWolfId());
    }

    @Test
    public void clairvoyanceTargetIsSparsePersistentValidatedAndDurable() {
        PlayerSpellData source = new PlayerSpellData();
        assertNull(source.getClairvoyanceTarget());
        assertFalse(
            source.writePersistentData()
                .hasKey("clairvoyanceTarget", NBT.TAG_COMPOUND));

        ClairvoyanceTarget target = new ClairvoyanceTarget(-1, 120, 73, -45);
        assertTrue(source.setClairvoyanceTarget(target));
        assertFalse(source.setClairvoyanceTarget(target));
        NBTTagCompound persisted = source.writePersistentData();
        assertTrue(persisted.hasKey("clairvoyanceTarget", NBT.TAG_COMPOUND));

        PlayerSpellData decoded = new PlayerSpellData();
        decoded.readPersistentData(persisted, snapshot(2));
        assertEquals(target, decoded.getClairvoyanceTarget());

        PlayerSpellData clone = new PlayerSpellData();
        clone.copyDurableFrom(decoded);
        assertEquals(target, clone.getClairvoyanceTarget());

        persisted.setInteger("version", 4);
        PlayerSpellData versionFour = new PlayerSpellData();
        versionFour.readPersistentData(persisted, snapshot(2));
        assertNull(versionFour.getClairvoyanceTarget());

        persisted.setInteger("version", PlayerSpellData.DATA_VERSION);
        persisted.getCompoundTag("clairvoyanceTarget")
            .setInteger("y", 256);
        PlayerSpellData invalid = new PlayerSpellData();
        invalid.readPersistentData(persisted, snapshot(2));
        assertNull(invalid.getClairvoyanceTarget());
    }

    @Test
    public void wormholeMarkIsSparsePersistentDurableAndClearable() {
        PlayerSpellData source = new PlayerSpellData();
        assertNull(source.getWormholeMark());
        assertFalse(
            source.writePersistentData()
                .hasKey("wormholeMark", NBT.TAG_COMPOUND));

        WormholeMark mark = new WormholeMark(-1, 120, 73, -45, 3);
        assertTrue(source.setWormholeMark(mark));
        assertFalse(source.setWormholeMark(mark));
        NBTTagCompound persisted = source.writePersistentData();
        assertTrue(persisted.hasKey("wormholeMark", NBT.TAG_COMPOUND));

        PlayerSpellData decoded = new PlayerSpellData();
        decoded.readPersistentData(persisted, snapshot(2));
        assertEquals(mark, decoded.getWormholeMark());

        PlayerSpellData clone = new PlayerSpellData();
        clone.copyDurableFrom(decoded);
        assertEquals(mark, clone.getWormholeMark());

        persisted.setInteger("version", 7);
        PlayerSpellData versionSeven = new PlayerSpellData();
        versionSeven.readPersistentData(persisted, snapshot(2));
        assertNull(versionSeven.getWormholeMark());

        assertTrue(decoded.setWormholeMark(null));
        assertNull(decoded.getWormholeMark());
        assertFalse(
            decoded.writePersistentData()
                .hasKey("wormholeMark", NBT.TAG_COMPOUND));
    }

    @Test
    public void soulbindingTargetsPersistAcrossDimensionsButNotDeathOrClientSync() {
        UUID firstTarget = UUID.fromString("615ac184-c9e4-490b-b0b4-e076313e2531");
        UUID secondTarget = UUID.fromString("4e54eeca-c117-49db-a75d-9ac4a29873f4");
        PlayerSpellData source = new PlayerSpellData();
        assertTrue(source.addSoulboundTarget(firstTarget));
        assertTrue(source.addSoulboundTarget(secondTarget));
        assertFalse(source.addSoulboundTarget(firstTarget));

        NBTTagCompound persisted = source.writePersistentData();
        assertTrue(persisted.hasKey("soulboundTargets", NBT.TAG_LIST));
        assertFalse(
            source.writeSyncData()
                .hasKey("soulboundTargets"));

        PlayerSpellData decoded = new PlayerSpellData();
        decoded.readPersistentData(persisted, snapshot(2));
        assertEquals(
            new java.util.LinkedHashSet<>(java.util.Arrays.asList(firstTarget, secondTarget)),
            decoded.getSoulboundTargets());

        PlayerSpellData dimensionClone = new PlayerSpellData();
        dimensionClone.copyDurableFrom(decoded);
        dimensionClone.copyDimensionPersistentFrom(decoded);
        assertEquals(decoded.getSoulboundTargets(), dimensionClone.getSoulboundTargets());

        PlayerSpellData deathClone = new PlayerSpellData();
        deathClone.copyDurableFrom(decoded);
        assertTrue(
            deathClone.getSoulboundTargets()
                .isEmpty());

        decoded.copyDurableFrom(decoded);
        decoded.copyDimensionPersistentFrom(decoded);
        assertEquals(dimensionClone.getSoulboundTargets(), decoded.getSoulboundTargets());

        persisted.setInteger("version", 5);
        PlayerSpellData versionFive = new PlayerSpellData();
        versionFive.readPersistentData(persisted, snapshot(2));
        assertTrue(
            versionFive.getSoulboundTargets()
                .isEmpty());
    }

    @Test
    public void durableCopyKeepsProgressButClearsTransientAndObsoleteState() {
        PlayerSpellData source = new PlayerSpellData();
        NBTTagCompound sync = new NBTTagCompound();
        sync.setInteger("version", PlayerSpellData.DATA_VERSION);
        sync.setTag("discovered", stringList(FIRST.toString()));
        sync.setTag("cooldowns", cooldowns(FIRST, 2));
        sync.setString("activeSpell", SECOND.toString());
        sync.setInteger("activeTicks", 20);
        source.readSyncData(sync, snapshot(2));
        UUID spiritWolf = UUID.fromString("b7802eb8-4a88-481e-9fb2-75924c2bb0be");
        UUID spiritHorse = UUID.fromString("c13d41ca-2ee2-445d-bf80-1e7081de1105");
        source.setActiveSpiritWolfId(spiritWolf);
        source.setActiveSpiritHorseId(spiritHorse);
        source.tick();

        PlayerSpellData clone = new PlayerSpellData();
        clone.copyDurableFrom(source);

        assertTrue(clone.isDiscovered(FIRST));
        assertFalse(
            clone.writePersistentData()
                .hasKey("cooldowns"));
        assertNull(clone.getActiveSpell());
        assertEquals(0, clone.getActiveTicks());
        assertEquals(0, clone.getScrollCooldown());
        assertEquals(spiritWolf, clone.getActiveSpiritWolfId());
        assertEquals(spiritHorse, clone.getActiveSpiritHorseId());
    }

    @Test
    public void scrollCooldownIsSharedTransientAndTicksOnBothSides() {
        PlayerSpellData data = new PlayerSpellData();
        NBTTagCompound sync = new NBTTagCompound();
        sync.setInteger("version", PlayerSpellData.DATA_VERSION);
        sync.setInteger("scrollCooldown", 3);
        data.readSyncData(sync, snapshot(2));

        assertEquals(3, data.getScrollCooldown());
        data.tick();
        assertEquals(2, data.getScrollCooldown());
        data.setScrollCooldown(-4);
        assertEquals(0, data.getScrollCooldown());
    }

    @Test
    public void unsupportedVersionResetsInsteadOfRetainingOldState() {
        PlayerSpellData data = new PlayerSpellData();
        NBTTagCompound valid = new NBTTagCompound();
        valid.setInteger("version", PlayerSpellData.DATA_VERSION);
        valid.setTag("discovered", stringList(FIRST.toString()));
        data.readPersistentData(valid, snapshot(1));
        assertTrue(data.isDiscovered(FIRST));

        NBTTagCompound future = new NBTTagCompound();
        future.setInteger("version", PlayerSpellData.DATA_VERSION + 1);
        future.setTag("discovered", stringList(FIRST.toString()));
        data.readPersistentData(future, snapshot(1));

        assertEquals(Collections.singleton(SpellIds.MAGIC_MISSILE), data.getDiscoveredSpells());
    }

    @Test
    public void magicMissileIsImplicitlyDiscoveredAndNotSerialized() throws Exception {
        Field currentField = SpellDataManager.class.getDeclaredField("current");
        currentField.setAccessible(true);
        Object previous = currentField.get(null);
        currentField.set(null, SpellSnapshot.create(Collections.singletonList(definition(SpellIds.MAGIC_MISSILE))));
        try {
            PlayerSpellData data = new PlayerSpellData();

            assertTrue(data.isDiscovered(SpellIds.MAGIC_MISSILE));
            assertFalse(data.discover(SpellIds.MAGIC_MISSILE));
            data.recordSuccessfulCast(SpellIds.MAGIC_MISSILE);

            assertFalse(
                data.writePersistentData()
                    .hasKey("discovered", NBT.TAG_LIST));
        } finally {
            currentField.set(null, previous);
        }
    }

    @Test
    public void noneSentinelCanNeverBeDiscovered() throws Exception {
        Field currentField = SpellDataManager.class.getDeclaredField("current");
        currentField.setAccessible(true);
        Object previous = currentField.get(null);
        currentField.set(
            null,
            SpellSnapshot
                .create(java.util.Arrays.asList(definition(SpellIds.NONE), definition(SpellIds.MAGIC_MISSILE))));
        try {
            PlayerSpellData data = new PlayerSpellData();
            assertFalse(data.isDiscovered(SpellIds.NONE));
            assertFalse(data.discover(SpellIds.NONE));
            assertFalse(
                data.writePersistentData()
                    .hasKey("discovered", NBT.TAG_LIST));
        } finally {
            currentField.set(null, previous);
        }
    }

    @Test
    public void serializedCollectionsHaveDeterministicOrder() {
        PlayerSpellData first = new PlayerSpellData();
        NBTTagCompound firstInput = new NBTTagCompound();
        firstInput.setInteger("version", PlayerSpellData.DATA_VERSION);
        firstInput.setTag("discovered", stringList(SECOND.toString(), FIRST.toString()));
        first.readPersistentData(firstInput, snapshot(2));

        PlayerSpellData second = new PlayerSpellData();
        NBTTagCompound secondInput = new NBTTagCompound();
        secondInput.setInteger("version", PlayerSpellData.DATA_VERSION);
        secondInput.setTag("discovered", stringList(FIRST.toString(), SECOND.toString()));
        second.readPersistentData(secondInput, snapshot(2));

        assertEquals(
            first.writePersistentData()
                .toString(),
            second.writePersistentData()
                .toString());
    }

    @Test
    public void successfulCastBookkeepingDoesNotBypassDiscoveryEvent() throws Exception {
        Field currentField = SpellDataManager.class.getDeclaredField("current");
        currentField.setAccessible(true);
        Object previous = currentField.get(null);
        currentField.set(null, snapshot(2));
        try {
            PlayerSpellData data = new PlayerSpellData();

            data.recordSuccessfulCast(FIRST);

            assertFalse(data.isDiscovered(FIRST));
            assertEquals(
                FIRST,
                data.getRecentSpells()
                    .get(0));
            assertFalse(
                data.writePersistentData()
                    .hasKey("cooldowns"));
        } finally {
            currentField.set(null, previous);
        }
    }

    @Test
    public void recentHistoryKeepsDuplicatesAndUsesTimestampedExpiry() throws Exception {
        Field currentField = SpellDataManager.class.getDeclaredField("current");
        currentField.setAccessible(true);
        Object previous = currentField.get(null);
        currentField.set(null, snapshot(2));
        try {
            PlayerSpellData data = new PlayerSpellData();
            data.recordSuccessfulCast(FIRST, 100);
            data.recordSuccessfulCast(FIRST, 110);
            data.recordSuccessfulCast(SECOND, 120);
            data.recordSuccessfulCast(FIRST, 130);

            assertEquals(java.util.Arrays.asList(FIRST, FIRST, SECOND, FIRST), data.getRecentSpells());
            assertEquals(3, data.countRecentCasts(FIRST, 140, 60));
            assertEquals(2, data.countRecentCasts(FIRST, 165, 60));
            assertEquals(0, data.countRecentCasts(FIRST, 190, 60));

            data.recordSuccessfulCast(SECOND, 140);
            data.recordSuccessfulCast(SECOND, 150);
            assertEquals(
                PlayerSpellData.RECENT_SPELL_LIMIT,
                data.getRecentSpells()
                    .size());
            assertEquals(
                FIRST,
                data.getRecentSpells()
                    .get(0));
            assertEquals(
                SECOND,
                data.getRecentSpells()
                    .get(4));
        } finally {
            currentField.set(null, previous);
        }
    }

    @Test
    public void highestReachedTierOnlyMovesForwardAndPersists() {
        PlayerSpellData data = new PlayerSpellData();
        assertEquals(SpellTier.NOVICE, data.getHighestTierReached());
        assertTrue(data.hasReachedTier(SpellTier.NOVICE));
        assertFalse(data.hasReachedTier(SpellTier.APPRENTICE));
        assertTrue(data.markTierReached(SpellTier.ADVANCED));
        assertFalse(data.markTierReached(SpellTier.APPRENTICE));

        PlayerSpellData restored = new PlayerSpellData();
        restored.readPersistentData(data.writePersistentData(), snapshot(2));
        assertEquals(SpellTier.ADVANCED, restored.getHighestTierReached());
        assertTrue(restored.hasReachedTier(SpellTier.APPRENTICE));
        assertFalse(restored.hasReachedTier(SpellTier.MASTER));
    }

    @Test
    public void versionOneMigrationKeepsDurableDataAndDropsUntimedRecentHistory() {
        NBTTagCompound legacy = new NBTTagCompound();
        legacy.setInteger("version", 1);
        legacy.setTag("discovered", stringList(FIRST.toString()));
        legacy.setTag("recent", stringList(FIRST.toString(), SECOND.toString()));

        PlayerSpellData data = new PlayerSpellData();
        data.readPersistentData(legacy, snapshot(2));

        assertTrue(data.isDiscovered(FIRST));
        assertTrue(
            data.getRecentSpells()
                .isEmpty());
        assertEquals(SpellTier.NOVICE, data.getHighestTierReached());
    }

    @Test
    public void transportationDestinationsAreValidatedDeduplicatedAndBounded() {
        TransportationDestination first = destination(0, 1);
        TransportationDestination second = destination(0, 2);
        TransportationDestination third = destination(-1, 3);
        TransportationDestination fourth = destination(7, 4);
        TransportationDestination ignoredFifth = destination(9, 5);
        NBTTagList destinations = new NBTTagList();
        destinations.appendTag(destinationTag(0, 0, -1, 0));
        destinations.appendTag(destinationTag(first));
        destinations.appendTag(destinationTag(first));
        destinations.appendTag(destinationTag(second));
        destinations.appendTag(destinationTag(third));
        destinations.appendTag(destinationTag(fourth));
        destinations.appendTag(destinationTag(ignoredFifth));
        NBTTagCompound input = new NBTTagCompound();
        input.setInteger("version", PlayerSpellData.DATA_VERSION);
        input.setTag("transportationDestinations", destinations);

        PlayerSpellData data = new PlayerSpellData();
        data.readPersistentData(input, snapshot(2));

        assertEquals(java.util.Arrays.asList(first, second, third, fourth), data.getTransportationDestinations());
        assertEquals(
            PlayerSpellData.TRANSPORTATION_DESTINATION_LIMIT,
            data.writePersistentData()
                .getTagList("transportationDestinations", NBT.TAG_COMPOUND)
                .tagCount());
    }

    @Test
    public void registeringWithoutCharmKeepsOneMostRecentDestination() {
        PlayerSpellData data = new PlayerSpellData();
        TransportationDestination first = destination(0, 1);
        TransportationDestination second = destination(0, 2);

        assertTrue(data.setTransportationDestination(first));
        assertTrue(data.setTransportationDestination(second));
        assertFalse(data.setTransportationDestination(second));

        assertEquals(Collections.singletonList(second), data.getTransportationDestinations());
    }

    @Test
    public void ancientCompassDestinationsToggleEvictOldestAndTrackMostRecentUse() {
        PlayerSpellData data = new PlayerSpellData();
        TransportationDestination first = destination(0, 1);
        TransportationDestination second = destination(0, 2);
        TransportationDestination third = destination(0, 3);
        TransportationDestination fourth = destination(0, 4);
        TransportationDestination fifth = destination(0, 5);

        assertNull(data.toggleTransportationDestination(first));
        assertNull(data.toggleTransportationDestination(second));
        assertNull(data.toggleTransportationDestination(third));
        assertNull(data.toggleTransportationDestination(fourth));
        assertEquals(first, data.toggleTransportationDestination(fifth));
        assertEquals(java.util.Arrays.asList(second, third, fourth, fifth), data.getTransportationDestinations());

        assertNull(data.toggleTransportationDestination(third));
        assertFalse(data.hasTransportationDestination(third));
        assertTrue(data.markTransportationDestinationUsed(second));
        assertEquals(java.util.Arrays.asList(fourth, fifth, second), data.getTransportationDestinations());
        assertFalse(data.markTransportationDestinationUsed(first));
    }

    @Test
    public void transportationDestinationPersistsAcrossDurableCopyButNotVersionTwoData() {
        PlayerSpellData source = new PlayerSpellData();
        TransportationDestination destination = destination(-1, 42);
        source.setTransportationDestination(destination);

        PlayerSpellData clone = new PlayerSpellData();
        clone.copyDurableFrom(source);
        assertEquals(Collections.singletonList(destination), clone.getTransportationDestinations());

        NBTTagCompound oldData = source.writePersistentData();
        oldData.setInteger("version", 2);
        PlayerSpellData migrated = new PlayerSpellData();
        migrated.readPersistentData(oldData, snapshot(2));
        assertTrue(
            migrated.getTransportationDestinations()
                .isEmpty());
    }

    @Test
    public void emptyTransportationHistoryDoesNotCreateAnNbtList() {
        assertFalse(
            new PlayerSpellData().writePersistentData()
                .hasKey("transportationDestinations", NBT.TAG_LIST));
    }

    @Test
    public void transportationCountdownIsTransientAndFiresExactlyOnce() {
        PlayerSpellData data = new PlayerSpellData();
        data.startTransportationCountdown(2);

        assertEquals(2, data.getTransportationCountdown());
        assertFalse(data.tickTransportationCountdown());
        assertTrue(data.tickTransportationCountdown());
        assertFalse(data.tickTransportationCountdown());
        assertEquals(0, data.getTransportationCountdown());
        assertFalse(
            data.writeSyncData()
                .hasKey("transportationCountdown"));

        PlayerSpellData clone = new PlayerSpellData();
        clone.copyDurableFrom(data);
        assertEquals(0, clone.getTransportationCountdown());
    }

    @Test(expected = IllegalArgumentException.class)
    public void transportationCountdownMustBePositive() {
        new PlayerSpellData().startTransportationCountdown(0);
    }

    private static NBTTagList stringList(String... values) {
        NBTTagList list = new NBTTagList();
        for (String value : values) {
            list.appendTag(new NBTTagString(value));
        }
        return list;
    }

    private static NBTTagList allies(UUID... values) {
        NBTTagList list = new NBTTagList();
        for (UUID value : values) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setLong("most", value.getMostSignificantBits());
            entry.setLong("least", value.getLeastSignificantBits());
            list.appendTag(entry);
        }
        return list;
    }

    private static NBTTagList recentCasts(Object... values) {
        NBTTagList list = new NBTTagList();
        for (int index = 0; index < values.length; index += 2) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setString("spell", values[index].toString());
            entry.setLong("time", (Long) values[index + 1]);
            list.appendTag(entry);
        }
        return list;
    }

    private static NBTTagList cooldowns(Object... values) {
        NBTTagList list = new NBTTagList();
        for (int index = 0; index < values.length; index += 2) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setString("spell", values[index].toString());
            entry.setInteger("ticks", (Integer) values[index + 1]);
            list.appendTag(entry);
        }
        return list;
    }

    private static TransportationDestination destination(int dimension, int offset) {
        return new TransportationDestination(dimension, offset, 60 + offset, -offset);
    }

    private static NBTTagCompound destinationTag(TransportationDestination destination) {
        return destinationTag(destination.getDimension(), destination.getX(), destination.getY(), destination.getZ());
    }

    private static NBTTagCompound destinationTag(int dimension, int x, int y, int z) {
        NBTTagCompound entry = new NBTTagCompound();
        entry.setInteger("dimension", dimension);
        entry.setInteger("x", x);
        entry.setInteger("y", y);
        entry.setInteger("z", z);
        return entry;
    }

    private static SpellSnapshot snapshot(int size) {
        List<SpellDefinition> definitions = new ArrayList<>();
        definitions.add(definition(FIRST));
        if (size > 1) {
            definitions.add(definition(SECOND));
        }
        for (int index = 2; index < size; index++) {
            definitions.add(definition(id("spell_" + index)));
        }
        return SpellSnapshot.create(definitions);
    }

    private static SpellDefinition definition(ResourceLocation id) {
        Map<SpellAvailability, Boolean> availability = new EnumMap<>(SpellAvailability.class);
        for (SpellAvailability source : SpellAvailability.values()) {
            availability.put(source, true);
        }
        return new SpellDefinition(
            id,
            id,
            availability,
            SpellTier.NOVICE,
            SpellElement.MAGIC,
            SpellType.UTILITY,
            0,
            0,
            0,
            SpellProperties.empty());
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation("uraltezauber", path);
    }
}
