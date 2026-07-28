package org.fentanylsolutions.uraltezauber.common.ownership;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.UUID;

import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.junit.Test;

public class SpellRelationsTest {

    private static final UUID PROVIDER_OWNER = UUID.fromString("9265ac2b-12df-42dd-abf4-4f59c69aa4b6");
    private static final UUID PROVIDER_TARGET = UUID.fromString("1056495a-bd08-45b8-8e84-266627afcae0");

    static {
        SpellRelations.registerProvider(
            new ResourceLocation("uraltezauber", "relations_test"),
            (owner, target) -> owner.getId()
                .equals(PROVIDER_OWNER)
                && target.getId()
                    .equals(PROVIDER_TARGET));
    }

    @Test
    public void everyOwnerIsAlliedWithItself() {
        OwnerIdentity owner = OwnerIdentity.of(UUID.randomUUID());
        assertTrue(SpellRelations.isAllied(owner, owner));
    }

    @Test
    public void providersAreDirectional() {
        OwnerIdentity owner = OwnerIdentity.of(PROVIDER_OWNER);
        OwnerIdentity target = OwnerIdentity.of(PROVIDER_TARGET);

        assertTrue(SpellRelations.isAllied(owner, target));
        assertFalse(SpellRelations.isAllied(target, owner));
    }
}
