package industries.angelic.uraltezauber.common.entity;

import static org.junit.Assert.*;

import net.minecraft.entity.passive.EntityPig;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Vec3;

import org.junit.Test;

import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.testutil.SpellTestWorld;
import io.netty.buffer.Unpooled;

public class EntityIceballTest {

    @Test
    public void configuredCloudHasBoundedLifetimeAndPersistentOwnerAndFrostPayload() {
        var world = new SpellTestWorld();
        world.setTotalWorldTime(100);
        var owner = new EntityPig(world);
        var ball = new EntityIceball(world, OwnerIdentity.of(owner), 1, 64, 3);
        ball.configure(5, 100, 0, Vec3.createVectorHelper(0, 0, 1), 20);
        assertEquals(1.25, ball.motionZ, 0.00001);
        assertEquals(0, ball.getGravityVelocity(), 0);
        assertEquals(0.5, ball.width, 0);
        assertFalse(ball.canRenderOnFire());
        NBTTagCompound tag = new NBTTagCompound();
        ball.writeEntityToNBT(tag);
        assertEquals(116, tag.getLong("expiresAt"));
        assertEquals(100, tag.getInteger("duration"));
        assertEquals(5, tag.getFloat("damage"), 0);
        var copy = new EntityIceball(world);
        copy.readEntityFromNBT(tag);
        assertEquals(owner.getUniqueID(), copy.getSpellOwnerId());
        var buffer = Unpooled.buffer();
        ball.writeSpawnData(buffer);
        var client = new EntityIceball(world);
        client.readSpawnData(buffer);
        assertEquals(ball.getSpellOwnerId(), client.getSpellOwnerId());
        assertEquals(5, client.getSpellDamage(), 0);
        assertEquals(0, buffer.readableBytes());
        buffer.release();
        var stored = new NBTTagCompound();
        copy.writeEntityToNBT(stored);
        assertEquals(116, stored.getLong("expiresAt"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void invalidRangeCannotMakeAnUnboundedProjectile() {
        var world = new SpellTestWorld();
        var owner = new EntityPig(world);
        new EntityIceball(world, OwnerIdentity.of(owner), 0, 64, 0)
            .configure(5, 100, 0, Vec3.createVectorHelper(0, 0, 1), Double.NaN);
    }
}
