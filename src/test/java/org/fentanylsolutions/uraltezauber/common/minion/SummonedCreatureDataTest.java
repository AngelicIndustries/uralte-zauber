package org.fentanylsolutions.uraltezauber.common.minion;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.UUID;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class SummonedCreatureDataTest {

    @Test
    public void finiteLifetimeExpiresExactlyAtZero() {
        SummonedCreatureData data = new SummonedCreatureData(new EntityZombie((World) null));
        data.setRemainingLifetimeTicks(2);

        assertFalse(data.tickLifetime());
        assertTrue(data.tickLifetime());
    }

    @Test
    public void zeroLifetimeIsUnlimited() {
        SummonedCreatureData data = new SummonedCreatureData(new EntityZombie((World) null));

        assertFalse(data.tickLifetime());
        assertFalse(data.tickLifetime());
    }

    @Test
    public void uninitializedStateHasNoSyntheticSelfOwner() {
        EntityZombie host = new EntityZombie((World) null);
        SummonedCreatureData data = new SummonedCreatureData(host);

        assertFalse(data.hasOwner());
        assertFalse(
            host.getUniqueID()
                .equals(data.getOwnerId()));
    }

    @Test
    public void spawnDataRetainsOwnerNameWithoutAPlayerDataEntry() {
        SummonedCreatureData original = new SummonedCreatureData(new EntityZombie((World) null));
        original.setOwner(new NamedZombie());
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        SummonedCreatureData decoded = new SummonedCreatureData(new EntityZombie((World) null));
        decoded.readSpawnData(buffer);

        assertEquals("TestWizard", decoded.getOwnerName());
    }

    @Test
    public void positionalSummonRetainsUnloadedOwnerWithoutInventingAName() {
        UUID ownerId = UUID.randomUUID();
        SummonedCreatureData data = new SummonedCreatureData(new EntityZombie((World) null));

        data.setOwner(OwnerIdentity.of(ownerId));

        assertTrue(data.hasOwner());
        assertEquals(ownerId, data.getOwnerId());
        assertEquals("", data.getOwnerName());
    }

    private static final class NamedZombie extends EntityZombie {

        private NamedZombie() {
            super(null);
        }

        @Override
        public String getCommandSenderName() {
            return "TestWizard";
        }
    }
}
