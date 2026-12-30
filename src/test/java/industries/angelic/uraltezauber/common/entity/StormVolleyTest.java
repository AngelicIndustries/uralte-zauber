package industries.angelic.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;

import org.junit.Test;

import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.testutil.SpellTestWorld;

public class StormVolleyTest {

    @Test
    public void widerStormsBuildUpToFourShotsPerTick() {
        assertEquals(120, shots(2, 120));
        assertEquals(35, shots(3, 20));
        assertEquals(50, shots(4, 20));
        assertEquals(65, shots(5, 20));
        assertEquals(1440, shots(6, 360));
        assertEquals(80, shots(64, 20));
    }

    private static int shots(double radius, int ticks) {
        int total = 0;
        for (int tick = 1; tick <= ticks; tick++) {
            int count = StormVolley.count(radius, tick);
            assertTrue(count >= 1 && count <= 4);
            total += count;
        }
        return total;
    }

    @Test
    public void onlyExtraArrowsFadeSoonAfterLandingEvenAfterReload() {
        var world = new SpellTestWorld();
        var owner = OwnerIdentity.of(new EntityZombie(world));
        var original = new EntityRainArrow(world, owner, 7);
        assertFalse(original.shouldExpireInGround(100));
        var extra = new EntityRainArrow(world, owner, 7, true);
        var nbt = new NBTTagCompound();
        extra.writeEntityToNBT(nbt);
        var copy = new EntityRainArrow(world);
        copy.readEntityFromNBT(nbt);
        assertFalse(copy.shouldExpireInGround(39));
        assertTrue(copy.shouldExpireInGround(40));
    }
}
