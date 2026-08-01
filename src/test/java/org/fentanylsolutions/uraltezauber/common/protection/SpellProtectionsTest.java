package org.fentanylsolutions.uraltezauber.common.protection;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.api.protection.SpellProtectionProvider;
import org.junit.Test;

public class SpellProtectionsTest {

    private static final UUID DENIED_OWNER = UUID.fromString("51f700ba-85bc-4450-90fc-1bd83ec83934");

    static {
        SpellProtections
            .registerProvider(new ResourceLocation("uraltezauber", "protection_test"), new SpellProtectionProvider() {

                @Override
                public boolean canDamage(OwnerIdentity owner, Entity target) {
                    return !owner.getId()
                        .equals(DENIED_OWNER);
                }

                @Override
                public boolean canEditBlock(OwnerIdentity owner, World world, int x, int y, int z) {
                    return !owner.getId()
                        .equals(DENIED_OWNER);
                }
            });
    }

    @Test
    public void everyRegisteredProviderCanVetoDamage() {
        DummyEntity target = new DummyEntity();

        assertFalse(SpellProtections.canDamage(OwnerIdentity.of(DENIED_OWNER), target));
        assertTrue(SpellProtections.canDamage(OwnerIdentity.of(UUID.randomUUID()), target));
        assertFalse(SpellProtections.canMove(OwnerIdentity.of(DENIED_OWNER), target));
        assertTrue(SpellProtections.canMove(OwnerIdentity.of(UUID.randomUUID()), target));
    }

    private static final class DummyEntity extends Entity {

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
}
