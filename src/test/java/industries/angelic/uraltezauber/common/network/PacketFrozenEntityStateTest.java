package industries.angelic.uraltezauber.common.network;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Collections;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.world.World;

import org.junit.Test;

import industries.angelic.uraltezauber.common.statue.FrozenEntityState;
import industries.angelic.uraltezauber.common.statue.MultipartEntitySupport;
import industries.angelic.uraltezauber.common.statue.StatueMaterial;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class PacketFrozenEntityStateTest {

    @Test
    public void roundTripRetainsFrozenPoseAndHitCounter() {
        EntityZombie zombie = new EntityZombie((World) null);
        FrozenEntityState
            .applyClient(zombie, new FrozenEntityState.Snapshot(true, 500, 2, -1, 3.5, 72, -9.25, 80, -15, 77, 65));
        PacketFrozenEntityState original = new PacketFrozenEntityState(zombie);
        ByteBuf buffer = Unpooled.buffer();

        original.toBytes(buffer);
        PacketFrozenEntityState decoded = new PacketFrozenEntityState();
        decoded.fromBytes(buffer);

        assertTrue(decoded.isValid());
        assertEquals(
            2,
            decoded.snapshot()
                .hitsRemaining());
        assertEquals(
            -1,
            decoded.snapshot()
                .dimension());
        assertEquals(
            3.5,
            decoded.snapshot()
                .x(),
            0);
        assertEquals(
            77,
            decoded.snapshot()
                .headYaw(),
            0);
    }

    @Test
    public void roundTripRetainsAuthoritativeMultipartPose() {
        EntityZombie zombie = new EntityZombie((World) null);
        FrozenEntityState
            .applyClient(zombie, new FrozenEntityState.Snapshot(true, 500, 2, -1, 3.5, 72, -9.25, 80, -15, 77, 65));
        MultipartEntitySupport.PartSnapshot part = new MultipartEntitySupport.PartSnapshot(
            42,
            3,
            10.25,
            80.5,
            -7.75,
            45,
            -20,
            40,
            35,
            123,
            new MultipartEntitySupport.PartBox(-0.5, 0, -2, 0.5, 1.25, 2));
        PacketFrozenEntityState original = new PacketFrozenEntityState(zombie, Collections.singletonList(part));
        ByteBuf buffer = Unpooled.buffer();

        original.toBytes(buffer);
        PacketFrozenEntityState decoded = new PacketFrozenEntityState();
        decoded.fromBytes(buffer);

        assertTrue(decoded.isValid());
        assertEquals(
            1,
            decoded.partSnapshots()
                .size());
        MultipartEntitySupport.PartSnapshot decodedPart = decoded.partSnapshots()
            .get(0);
        assertEquals(42, decodedPart.entityId());
        assertEquals(3, decodedPart.partIndex());
        assertEquals(10.25, decodedPart.x(), 0);
        assertEquals(80.5, decodedPart.y(), 0);
        assertEquals(-7.75, decodedPart.z(), 0);
        assertEquals(45, decodedPart.yaw(), 0);
        assertEquals(-20, decodedPart.pitch(), 0);
        assertEquals(123, decodedPart.animationTicks());
        assertEquals(part.box(), decodedPart.box());
    }

    @Test
    public void roundTripRetainsStoneMaterialWithoutIceLifetimeFields() {
        EntityZombie zombie = new EntityZombie((World) null);
        FrozenEntityState.applyClient(
            zombie,
            new FrozenEntityState.Snapshot(StatueMaterial.STONE, 0, 0, -1, 3.5, 72, -9.25, 80, -15, 77, 65));
        PacketFrozenEntityState original = new PacketFrozenEntityState(zombie);
        ByteBuf buffer = Unpooled.buffer();

        original.toBytes(buffer);
        PacketFrozenEntityState decoded = new PacketFrozenEntityState();
        decoded.fromBytes(buffer);

        assertTrue(decoded.isValid());
        assertEquals(
            StatueMaterial.STONE,
            decoded.snapshot()
                .material());
        assertEquals(
            0,
            decoded.snapshot()
                .expiresAt());
        assertEquals(
            0,
            decoded.snapshot()
                .hitsRemaining());
    }
}
