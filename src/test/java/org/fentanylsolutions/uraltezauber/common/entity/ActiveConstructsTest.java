package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.world.ActiveConstructData.ConstructType;
import org.junit.Test;

public class ActiveConstructsTest {

    @Test
    public void replacementDismissesOnlyOlderMatchingConstructsFromTheSameOwner() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityZombie otherOwner = new EntityZombie((World) null);
        EntityPocketFurnace oldFurnace = furnace(owner);
        EntityPocketFurnace activeFurnace = furnace(owner);
        EntityPocketFurnace foreignFurnace = furnace(otherOwner);
        EntityPocketWorkbench workbench = new EntityPocketWorkbench(
            null,
            OwnerIdentity.of(owner),
            0,
            new net.minecraft.item.ItemStack[EntityPocketWorkbench.SLOT_COUNT]);

        int dismissed = ActiveConstructs.dismissReplaced(
            Arrays.asList(oldFurnace, activeFurnace, foreignFurnace, workbench),
            ConstructType.POCKET_FURNACE,
            owner.getUniqueID(),
            activeFurnace.getUniqueID());

        assertEquals(1, dismissed);
        assertTrue(oldFurnace.isDead);
        assertFalse(activeFurnace.isDead);
        assertFalse(foreignFurnace.isDead);
        assertFalse(workbench.isDead);
    }

    @Test
    public void onlyAnotherOwnersOverlapBlocksReplacement() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityZombie otherOwner = new EntityZombie((World) null);
        EntityPocketFurnace own = furnace(owner);
        EntityPocketFurnace foreign = furnace(otherOwner);

        assertFalse(ActiveConstructs.hasForeignOverlap(Collections.singletonList(own), owner.getUniqueID()));
        assertTrue(ActiveConstructs.hasForeignOverlap(Collections.singletonList(foreign), owner.getUniqueID()));
    }

    private static EntityPocketFurnace furnace(EntityZombie owner) {
        return new EntityPocketFurnace(null, OwnerIdentity.of(owner), 600, 0.75, 5, 60, 0, (UUID) null);
    }
}
