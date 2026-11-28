package industries.angelic.uraltezauber.client.render;

import static org.junit.Assert.assertEquals;

import net.minecraft.entity.monster.EntityZombie;

import org.junit.Test;

import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.common.entity.EntityDecay;

public class RenderDecayTest {

    @Test
    public void usesOfficialTenTickGrowthAndFiftyTickExpiryCurve() {
        EntityZombie owner = new EntityZombie(null);
        EntityDecay decay = new EntityDecay(null, OwnerIdentity.of(owner), 0, 0, 0, 400, 400);

        assertEquals(0, RenderDecay.smoothScale(decay, 0), 0);
        decay.ticksExisted = 5;
        assertEquals(Math.pow(0.5, 0.4), RenderDecay.smoothScale(decay, 0), 0.0001);
        decay.ticksExisted = 100;
        assertEquals(1, RenderDecay.smoothScale(decay, 0), 0);
        decay.ticksExisted = 375;
        assertEquals(Math.pow(0.5, 0.4), RenderDecay.smoothScale(decay, 0), 0.0001);
        decay.ticksExisted = 400;
        assertEquals(0, RenderDecay.smoothScale(decay, 0), 0);
    }
}
