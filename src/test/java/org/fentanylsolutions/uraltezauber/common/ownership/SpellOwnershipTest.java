package org.fentanylsolutions.uraltezauber.common.ownership;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.ISpellOwned;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.junit.Test;

public class SpellOwnershipTest {

    @Test
    public void resolvesNestedSpellEntitiesToTheirRootOwner() {
        DummyEntity player = new DummyEntity();
        OwnedEntity minion = new OwnedEntity(player);
        OwnedEntity projectile = new OwnedEntity(minion);

        OwnerIdentity resolved = SpellOwnership.resolve(projectile);

        assertEquals(player.getUniqueID(), resolved.getId());
        assertEquals(player, resolved.getEntity());
    }

    @Test
    public void retainsUnloadedOwnerId() {
        UUID ownerId = UUID.randomUUID();

        OwnerIdentity resolved = SpellOwnership.resolve(new OwnedEntity(ownerId));

        assertEquals(ownerId, resolved.getId());
        assertNull(resolved.getEntity());
    }

    @Test
    public void rejectsMismatchedAndCyclicOwnerChains() {
        OwnedEntity mismatched = new OwnedEntity(UUID.randomUUID());
        mismatched.owner = new DummyEntity();
        assertThrows(IllegalStateException.class, () -> SpellOwnership.resolve(mismatched));

        OwnedEntity first = new OwnedEntity(UUID.randomUUID());
        OwnedEntity second = new OwnedEntity(first);
        first.ownerId = second.getUniqueID();
        first.owner = second;
        assertThrows(IllegalStateException.class, () -> SpellOwnership.resolve(first));
    }

    private static class DummyEntity extends Entity {

        private DummyEntity() {
            super((World) null);
        }

        @Override
        protected void entityInit() {}

        @Override
        protected void readEntityFromNBT(NBTTagCompound compound) {}

        @Override
        protected void writeEntityToNBT(NBTTagCompound compound) {}
    }

    private static final class OwnedEntity extends DummyEntity implements ISpellOwned {

        private UUID ownerId;
        private Entity owner;

        private OwnedEntity(Entity owner) {
            this.ownerId = owner.getUniqueID();
            this.owner = owner;
        }

        private OwnedEntity(UUID ownerId) {
            this.ownerId = ownerId;
        }

        @Override
        public UUID getSpellOwnerId() {
            return ownerId;
        }

        @Override
        public Entity getSpellOwnerEntity() {
            return owner;
        }
    }
}
