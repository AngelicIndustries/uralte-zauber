package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.*;

import net.minecraft.entity.passive.EntityPig;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

public class GreaterTelekinesisBehaviorTest {

    @Test
    public void dampedHoldKeepsTwentyPercentOfMomentumAndBoundsNetworkVelocity() {
        assertEquals(.8, GreaterTelekinesisBehavior.heldVelocity(0, 1), 1e-10);
        assertEquals(.2, GreaterTelekinesisBehavior.heldVelocity(1, 0), 1e-10);
        assertEquals(3.9, GreaterTelekinesisBehavior.heldVelocity(0, 100), 0);
        assertEquals(-3.9, GreaterTelekinesisBehavior.heldVelocity(0, -100), 0);
        assertEquals(0, GreaterTelekinesisBehavior.heldVelocity(Double.NaN, 0), 0);
    }

    @Test
    public void playerOnlyRestrictionDoesNotChangeOtherContinuousRays() {
        var mob = new EntityPig(new SpellTestWorld());
        var origin = SpellCastOrigin.entity(mob, OwnerIdentity.of(mob));
        assertFalse(new GreaterTelekinesisBehavior().supportsCast(origin, SpellCastSource.NPC));
        assertFalse(new GreaterTelekinesisBehavior().supportsOrigin(origin));
        assertTrue(new FrostRayBehavior().supportsCast(origin, SpellCastSource.NPC));
        assertTrue(new FrostRayBehavior().supportsOrigin(origin));
    }
}
