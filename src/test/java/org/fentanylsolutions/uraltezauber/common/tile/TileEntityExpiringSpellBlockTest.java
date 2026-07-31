package org.fentanylsolutions.uraltezauber.common.tile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import org.junit.Test;

public class TileEntityExpiringSpellBlockTest {

    static {
        TileEntity.addMapping(TileEntityExpiringSpellBlock.class, "uraltezauber_test:expiring_spell_block");
    }

    @Test
    public void finiteLifetimeUsesAbsoluteWorldTimeAndSurvivesNbt() {
        TileEntityExpiringSpellBlock original = new TileEntityExpiringSpellBlock();
        original.initializeAt(100, 600);

        assertTrue(original.isInitialized());
        assertFalse(original.isPermanent());
        assertEquals(600, original.getLifetimeTicks());
        assertFalse(original.isExpiredAt(699));
        assertTrue(original.isExpiredAt(700));

        NBTTagCompound compound = new NBTTagCompound();
        original.writeToNBT(compound);
        TileEntityExpiringSpellBlock restored = new TileEntityExpiringSpellBlock();
        restored.readFromNBT(compound);

        assertTrue(restored.isInitialized());
        assertFalse(restored.isPermanent());
        assertEquals(600, restored.getLifetimeTicks());
        assertFalse(restored.isExpiredAt(699));
        assertTrue(restored.isExpiredAt(700));
    }

    @Test
    public void permanentLifetimeSurvivesNbtAndNeverExpires() {
        TileEntityExpiringSpellBlock original = new TileEntityExpiringSpellBlock();
        original.initializeAt(100, TileEntityExpiringSpellBlock.PERMANENT);

        NBTTagCompound compound = new NBTTagCompound();
        original.writeToNBT(compound);
        TileEntityExpiringSpellBlock restored = new TileEntityExpiringSpellBlock();
        restored.readFromNBT(compound);

        assertTrue(restored.isInitialized());
        assertTrue(restored.isPermanent());
        assertEquals(TileEntityExpiringSpellBlock.PERMANENT, restored.getLifetimeTicks());
        assertFalse(restored.isExpiredAt(Long.MAX_VALUE));
    }

    @Test
    public void malformedOrUnversionedNbtDoesNotCreateAValidLifetime() {
        NBTTagCompound unversioned = new NBTTagCompound();
        unversioned.setLong("createdAt", 100);
        unversioned.setLong("expiresAt", 700);

        TileEntityExpiringSpellBlock missingVersion = new TileEntityExpiringSpellBlock();
        missingVersion.readFromNBT(unversioned);
        assertFalse(missingVersion.isInitialized());

        NBTTagCompound malformed = new NBTTagCompound();
        malformed.setInteger("v", 1);
        malformed.setLong("createdAt", 700);
        malformed.setLong("expiresAt", 100);

        TileEntityExpiringSpellBlock invalidRange = new TileEntityExpiringSpellBlock();
        invalidRange.readFromNBT(malformed);
        assertFalse(invalidRange.isInitialized());
    }

    @Test
    public void rejectsZeroAndInvalidNegativeLifetimes() {
        TileEntityExpiringSpellBlock tile = new TileEntityExpiringSpellBlock();

        assertThrows(IllegalArgumentException.class, () -> tile.initializeAt(0, 0));
        assertThrows(IllegalArgumentException.class, () -> tile.initializeAt(0, -2));
        assertThrows(IllegalArgumentException.class, () -> tile.initializeAt(-1, 20));
    }
}
