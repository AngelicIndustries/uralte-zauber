package org.fentanylsolutions.uraltezauber.common.network;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;

import org.fentanylsolutions.uraltezauber.common.clairvoyance.ClairvoyancePath;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class PacketClairvoyancePathTest {

    @Test
    public void roundTripPreservesBoundedPathAndDuration() {
        ClairvoyancePath path = path();
        PacketClairvoyancePath outgoing = new PacketClairvoyancePath(path, 1800);
        ByteBuf buffer = Unpooled.buffer();
        outgoing.toBytes(buffer);

        PacketClairvoyancePath incoming = new PacketClairvoyancePath();
        incoming.fromBytes(buffer);

        assertEquals(
            path.points(),
            incoming.validatedPath()
                .points());
        assertEquals(1800, incoming.durationTicks());
        assertEquals(0, buffer.readableBytes());
    }

    @Test
    public void rejectsTruncatedOversizedAndTrailingPayloadsWithoutThrowing() {
        PacketClairvoyancePath packet = new PacketClairvoyancePath();
        ByteBuf truncated = Unpooled.buffer();
        truncated.writeInt(NetworkProtocol.VERSION);
        packet.fromBytes(truncated);
        assertNull(packet.validatedPath());
        assertEquals(0, truncated.readableBytes());

        ByteBuf oversized = Unpooled.buffer();
        oversized.writeInt(NetworkProtocol.VERSION);
        oversized.writeInt(1800);
        oversized.writeInt(ClairvoyancePath.MAX_PACKET_POINTS + 1);
        packet.fromBytes(oversized);
        assertNull(packet.validatedPath());

        ByteBuf trailing = Unpooled.buffer();
        new PacketClairvoyancePath(path(), 1800).toBytes(trailing);
        trailing.writeByte(1);
        packet.fromBytes(trailing);
        assertNull(packet.validatedPath());
        assertEquals(0, trailing.readableBytes());
    }

    @Test
    public void rejectsInvalidCoordinatesDurationAndProtocol() {
        ByteBuf coordinates = Unpooled.buffer();
        new PacketClairvoyancePath(path(), 1800).toBytes(coordinates);
        coordinates.setInt(16, 256);
        PacketClairvoyancePath packet = new PacketClairvoyancePath();
        packet.fromBytes(coordinates);
        assertNull(packet.validatedPath());

        ByteBuf duration = Unpooled.buffer();
        new PacketClairvoyancePath(path(), 1800).toBytes(duration);
        duration.setInt(4, 0);
        packet.fromBytes(duration);
        assertNull(packet.validatedPath());

        ByteBuf protocol = Unpooled.buffer();
        new PacketClairvoyancePath(path(), 1800).toBytes(protocol);
        protocol.setInt(0, NetworkProtocol.VERSION - 1);
        packet.fromBytes(protocol);
        assertNull(packet.validatedPath());
    }

    @Test
    public void pathConstructorEnforcesPointBounds() {
        assertTrue(
            path().points()
                .size() == 3);
        boolean emptyRejected = false;
        try {
            new ClairvoyancePath(java.util.Collections.emptyList());
        } catch (IllegalArgumentException expected) {
            emptyRejected = true;
        }
        assertTrue(emptyRejected);
        assertFalse(
            path().points()
                .isEmpty());
    }

    private static ClairvoyancePath path() {
        return new ClairvoyancePath(
            Arrays.asList(
                new ClairvoyancePath.Point(1, 64, 2),
                new ClairvoyancePath.Point(2, 64, 2),
                new ClairvoyancePath.Point(3, 65, 2)));
    }
}
