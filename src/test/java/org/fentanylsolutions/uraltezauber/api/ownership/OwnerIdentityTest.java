package org.fentanylsolutions.uraltezauber.api.ownership;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertThrows;

import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.junit.Test;

public class OwnerIdentityTest {

    @Test
    public void equalityUsesPersistentIdRatherThanLoadedEntity() {
        UUID id = UUID.randomUUID();
        DummyEntity entity = new DummyEntity();
        entity.setId(id);

        assertEquals(OwnerIdentity.of(id), OwnerIdentity.of(entity));
        assertNotEquals(OwnerIdentity.of(UUID.randomUUID()), OwnerIdentity.of(entity));
    }

    @Test
    public void rejectsLoadedEntityWithDifferentId() {
        assertThrows(IllegalArgumentException.class, () -> OwnerIdentity.of(UUID.randomUUID(), new DummyEntity()));
    }

    private static final class DummyEntity extends Entity {

        private DummyEntity() {
            super((World) null);
        }

        private void setId(UUID id) {
            entityUniqueID = id;
        }

        @Override
        protected void entityInit() {}

        @Override
        protected void readEntityFromNBT(NBTTagCompound compound) {}

        @Override
        protected void writeEntityToNBT(NBTTagCompound compound) {}
    }
}
