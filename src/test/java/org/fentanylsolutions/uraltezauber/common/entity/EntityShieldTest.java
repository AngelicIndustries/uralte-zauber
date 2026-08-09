package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntityShieldTest {

    private static final UUID OWNER = UUID.fromString("fda46183-2b65-4aa6-94b4-1427ac0efb13");

    @Test
    public void spawnPayloadRetainsOwnerAndBarrierShape() {
        EntityShield source = new EntityShield(null, OWNER);
        ByteBuf payload = Unpooled.buffer();
        source.writeSpawnData(payload);

        EntityShield decoded = new EntityShield(null);
        decoded.readSpawnData(payload);

        assertEquals(OWNER, decoded.getSpellOwnerId());
        assertEquals(1.2F, decoded.width, 0);
        assertEquals(1.4F, decoded.height, 0);
        assertTrue(decoded.noClip);
        assertTrue(decoded.ignoreFrustumCheck);
        assertTrue(decoded.canBeCollidedWith());
        assertFalse(decoded.canBePushed());
    }

    @Test
    public void barrierIsNeverPersisted() {
        EntityShield shield = new EntityShield(null, OWNER);

        assertFalse(shield.writeToNBTOptional(new NBTTagCompound()));
    }
}
