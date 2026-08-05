package org.fentanylsolutions.uraltezauber.common.world;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;

import org.fentanylsolutions.uraltezauber.common.world.ActiveConstructData.ConstructType;
import org.junit.Test;

public class ActiveConstructDataTest {

    @Test
    public void leasesPersistIndependentlyForEachConstructType() {
        UUID ownerId = UUID.randomUUID();
        UUID furnaceId = UUID.randomUUID();
        UUID workbenchId = UUID.randomUUID();
        ActiveConstructData original = new ActiveConstructData("test");
        original.activate(ConstructType.POCKET_FURNACE, ownerId, furnaceId);
        original.activate(ConstructType.POCKET_WORKBENCH, ownerId, workbenchId);
        NBTTagCompound serialized = new NBTTagCompound();

        original.writeToNBT(serialized);
        ActiveConstructData decoded = new ActiveConstructData("test");
        decoded.readFromNBT(serialized);

        assertEquals(furnaceId, decoded.getActive(ConstructType.POCKET_FURNACE, ownerId));
        assertEquals(workbenchId, decoded.getActive(ConstructType.POCKET_WORKBENCH, ownerId));
    }

    @Test
    public void newerLeaseRejectsStaleConstructWithoutClearingTheReplacement() {
        UUID ownerId = UUID.randomUUID();
        UUID oldId = UUID.randomUUID();
        UUID newId = UUID.randomUUID();
        ActiveConstructData data = new ActiveConstructData("test");

        assertTrue(data.claimOrValidate(ConstructType.POCKET_WORKBENCH, ownerId, oldId));
        assertEquals(oldId, data.activate(ConstructType.POCKET_WORKBENCH, ownerId, newId));
        assertFalse(data.claimOrValidate(ConstructType.POCKET_WORKBENCH, ownerId, oldId));
        assertFalse(data.clearIfActive(ConstructType.POCKET_WORKBENCH, ownerId, oldId));
        assertEquals(newId, data.getActive(ConstructType.POCKET_WORKBENCH, ownerId));
        assertTrue(data.clearIfActive(ConstructType.POCKET_WORKBENCH, ownerId, newId));
        assertNull(data.getActive(ConstructType.POCKET_WORKBENCH, ownerId));
    }
}
