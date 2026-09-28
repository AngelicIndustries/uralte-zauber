package org.fentanylsolutions.uraltezauber.common.network;

import static org.junit.Assert.*;

import org.junit.Test;

import io.netty.buffer.Unpooled;

public class PacketPossessionTest {

    @Test
    public void motionKeepsSubBlockPrecisionAndRejectsTruncation() {
        var bytes = Unpooled.buffer()
            .writeInt(0)
            .writeInt(2)
            .writeInt(12)
            .writeDouble(123.000012345)
            .writeDouble(64.000006789)
            .writeDouble(-42.000001234)
            .writeDouble(.012345)
            .writeDouble(-.0784)
            .writeDouble(.02468)
            .writeBoolean(true)
            .writeBoolean(false)
            .writeByte(3)
            .writeFloat(0);
        var decoded = new PacketPossessionMotion();
        decoded.fromBytes(bytes.copy());
        assertTrue(decoded.valid());
        var encoded = Unpooled.buffer();
        decoded.toBytes(encoded);
        assertEquals(bytes, encoded);
        decoded.fromBytes(bytes.readSlice(66));
        assertFalse(decoded.valid());
    }

    @Test
    public void inputRejectsNonfiniteOversizedAndInvalidControls() {
        assertTrue(input(1, -1, 90, -45, 7));
        assertTrue(input(0, 0, 0, 0, 8));
        assertFalse(input(Float.NaN, 0, 0, 0, 0));
        assertFalse(input(0, 2, 0, 0, 0));
        assertFalse(input(0, 0, Float.POSITIVE_INFINITY, 0, 0));
        assertFalse(input(0, 0, 0, 91, 0));
        assertTrue(input(0, 0, 0, 0, 16));
        assertTrue(input(0, 0, 0, 0, 32));
        assertFalse(input(0, 0, 0, 0, 64));
        var truncated = new PacketPossessionInput();
        truncated.fromBytes(
            Unpooled.buffer()
                .writeByte(0));
        assertFalse(truncated.valid());
    }

    private boolean input(float forward, float strafe, float yaw, float pitch, int flags) {
        var bytes = Unpooled.buffer();
        new PacketPossessionInput(forward, strafe, yaw, pitch, flags, 1).toBytes(bytes);
        var decoded = new PacketPossessionInput();
        decoded.fromBytes(bytes);
        return decoded.valid();
    }

    @Test
    public void stateRejectsSelfMountsAndAcceptsExplicitEnd() {
        assertTrue(state(1, 2));
        assertTrue(state(1, -1));
        assertFalse(state(1, 1));
        assertFalse(state(-1, 2));
        assertFalse(state(1, -2));
    }

    private boolean state(int player, int body) {
        var bytes = Unpooled.buffer();
        new PacketPossessionState(-1, player, body).toBytes(bytes);
        var decoded = new PacketPossessionState();
        decoded.fromBytes(bytes);
        return decoded.valid();
    }
}
