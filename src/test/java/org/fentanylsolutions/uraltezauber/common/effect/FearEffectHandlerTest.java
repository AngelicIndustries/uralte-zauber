package org.fentanylsolutions.uraltezauber.common.effect;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;

import java.util.UUID;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;

import org.junit.Test;

public class FearEffectHandlerTest {

    @Test
    public void fearSourceSurvivesEntityNbtAndCleansUpCompletely() {
        EntityZombie creature = new EntityZombie(null);
        UUID casterId = UUID.randomUUID();

        FearEffectHandler.setSource(creature, casterId);
        NBTTagCompound saved = new NBTTagCompound();
        creature.writeToNBT(saved);
        EntityZombie reloaded = new EntityZombie(null);
        reloaded.readFromNBT(saved);

        assertEquals(casterId, FearEffectHandler.getSource(reloaded));
        FearEffectHandler.clearSource(reloaded);
        assertNull(FearEffectHandler.getSource(reloaded));
        assertFalse(
            reloaded.getEntityData()
                .hasKey(FearEffectHandler.DATA_KEY));
    }

    @Test
    public void potencyLevelsExtendOfficialAvoidanceDistance() {
        assertEquals(16, FearEffectHandler.avoidanceDistance(0), 0);
        assertEquals(20, FearEffectHandler.avoidanceDistance(1), 0);
        assertEquals(24, FearEffectHandler.avoidanceDistance(2), 0);
        assertEquals(16, FearEffectHandler.avoidanceDistance(-1), 0);
    }
}
