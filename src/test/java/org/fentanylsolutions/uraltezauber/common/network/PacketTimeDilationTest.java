package org.fentanylsolutions.uraltezauber.common.network;

import static org.junit.Assert.*;

import java.util.Collections;

import org.junit.Test;

import io.netty.buffer.Unpooled;

public class PacketTimeDilationTest {

    @Test
    public void explicitTargetsAndCadencesRoundTrip() {
        var packet = new PacketTimeDilation(0, 100, Collections.singletonMap(42, 6));
        var bytes = Unpooled.buffer();
        packet.toBytes(bytes);
        var copy = new PacketTimeDilation();
        copy.fromBytes(bytes);
        assertTrue(copy.valid());
        assertEquals(Collections.singletonMap(42, 6), copy.intervals());
    }

    @Test
    public void oversizedTruncatedAndInvalidIntervalsAreRejected() {
        var bytes = Unpooled.buffer();
        bytes.writeInt(0);
        bytes.writeLong(100);
        bytes.writeShort(513);
        var packet = new PacketTimeDilation();
        packet.fromBytes(bytes);
        assertFalse(packet.valid());
        bytes.clear();
        bytes.writeInt(0);
        bytes.writeLong(100);
        bytes.writeShort(1);
        bytes.writeInt(42);
        bytes.writeByte(0);
        packet.fromBytes(bytes);
        assertFalse(packet.valid());
        bytes.clear();
        bytes.writeInt(0);
        packet.fromBytes(bytes);
        assertFalse(packet.valid());
    }
}
