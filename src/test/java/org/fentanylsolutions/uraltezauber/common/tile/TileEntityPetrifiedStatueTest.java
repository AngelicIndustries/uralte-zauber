package org.fentanylsolutions.uraltezauber.common.tile;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.nbt.NBTTagCompound;

import org.fentanylsolutions.uraltezauber.common.statue.StatuePose;
import org.junit.Test;

public class TileEntityPetrifiedStatueTest {

    @Test
    public void clipsEachCollisionSegmentToTheCapturedMob() {
        assertArrayEquals(
            new float[] { 0.2F, 0, 0.2F, 0.8F, 1, 0.8F },
            TileEntityPetrifiedStatue.segmentBounds(0.6F, 1.8F, 0.5, 0.5, 0, 2),
            0.00001F);
        assertArrayEquals(
            new float[] { 0.2F, 0, 0.2F, 0.8F, 0.8F, 0.8F },
            TileEntityPetrifiedStatue.segmentBounds(0.6F, 1.8F, 0.5, 0.5, 1, 2),
            0.00001F);
        assertArrayEquals(
            new float[] { 0, 0, 0, 1, 1, 1 },
            TileEntityPetrifiedStatue.segmentBounds(3, 3, 0.5, 0.5, 2, 3),
            0.00001F);
        assertArrayEquals(
            new float[] { 0, 0, 0.45F, 0.55F, 1, 1 },
            TileEntityPetrifiedStatue.segmentBounds(0.6F, 1.8F, 0.25, 0.75, 0, 2),
            0.00001F);
    }

    @Test
    public void oldSavedStatuesRemainCenteredWithoutOffsetTags() {
        TileEntityPetrifiedStatue statue = new TileEntityPetrifiedStatue();
        NBTTagCompound entity = new NBTTagCompound();
        entity.setString("id", "Zombie");
        entity.setLong("UUIDMost", 12);
        entity.setLong("UUIDLeast", 34);
        NBTTagCompound state = new NBTTagCompound();
        state.setInteger("v", 1);
        state.setTag("entity", entity);
        state.setInteger("parts", 1);

        statue.readFromNBT(state);

        assertTrue(statue.isInitialized());
        assertEquals(0.5, statue.getOffsetX(), 0);
        assertEquals(0.5, statue.getOffsetZ(), 0);
    }

    @Test
    public void persistsTheSameCompletePoseUsedByIceStatues() {
        StatuePose pose = new StatuePose(12.25, 64.0625, -8.5, 35, -10, 42, 30);
        NBTTagCompound entity = new NBTTagCompound();
        entity.setString("id", "Zombie");
        entity.setLong("UUIDMost", 12);
        entity.setLong("UUIDLeast", 34);
        NBTTagCompound state = new NBTTagCompound();
        state.setInteger("v", 1);
        state.setTag("entity", entity);
        state.setInteger("rootY", 64);
        state.setInteger("parts", 1);
        pose.writeTo(state, "statuePose");
        TileEntityPetrifiedStatue statue = new TileEntityPetrifiedStatue();

        statue.readFromNBT(state);

        assertTrue(statue.isInitialized());
        assertEquals(pose, statue.getCapturedPose());
        assertEquals(
            12,
            statue.getCapturedEntityUuid()
                .getMostSignificantBits());
        assertEquals(
            34,
            statue.getCapturedEntityUuid()
                .getLeastSignificantBits());

        NBTTagCompound migrated = new NBTTagCompound();
        statue.writeState(migrated, true);
        assertEquals(2, migrated.getInteger("v"));
        assertEquals(12, migrated.getLong("entityUuidMost"));
        assertEquals(34, migrated.getLong("entityUuidLeast"));
        assertFalse(migrated.hasKey("entity"));
        assertTrue(migrated.hasKey("legacyEntity", 10));
    }

    @Test
    public void currentStatuesStoreOnlyTheLiveEntityUuidAndPose() {
        StatuePose pose = new StatuePose(12.25, 64.0625, -8.5, 35, -10, 42, 30);
        NBTTagCompound state = new NBTTagCompound();
        state.setInteger("v", 2);
        state.setLong("entityUuidMost", 56);
        state.setLong("entityUuidLeast", 78);
        state.setInteger("rootY", 64);
        state.setInteger("parts", 1);
        state.setLong("minimumReleaseAt", 200);
        state.setLong("nextWeatherCheckAt", 400);
        pose.writeTo(state, "statuePose");
        TileEntityPetrifiedStatue statue = new TileEntityPetrifiedStatue();

        statue.readFromNBT(state);
        NBTTagCompound encoded = new NBTTagCompound();
        statue.writeState(encoded, true);

        assertTrue(statue.isInitialized());
        assertEquals(pose, statue.getCapturedPose());
        assertEquals(56, encoded.getLong("entityUuidMost"));
        assertEquals(78, encoded.getLong("entityUuidLeast"));
        assertFalse(encoded.hasKey("entity"));
        assertFalse(encoded.hasKey("legacyEntity"));
    }

    @Test
    public void reproducesOfficialDarknessBreakoutThreshold() {
        assertFalse(TileEntityPetrifiedStatue.shouldCrumble(8, 11));
        assertFalse(TileEntityPetrifiedStatue.shouldCrumble(0, 3));
        assertTrue(TileEntityPetrifiedStatue.shouldCrumble(0, 4));
        assertTrue(TileEntityPetrifiedStatue.shouldCrumble(7, 11));
    }
}
