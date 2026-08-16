package org.fentanylsolutions.uraltezauber.common.network;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class PacketStatusMessageTest {

    @Test
    public void roundTripsTranslationKey() {
        PacketStatusMessage outgoing = new PacketStatusMessage("spell.uraltezauber.invoke_weather.rain");
        ByteBuf buffer = Unpooled.buffer();
        outgoing.toBytes(buffer);

        PacketStatusMessage incoming = new PacketStatusMessage();
        incoming.fromBytes(buffer);

        assertEquals("spell.uraltezauber.invoke_weather.rain", incoming.validatedTranslationKey());
    }

    @Test
    public void rejectsUntrustedFormattingCharacters() {
        PacketStatusMessage outgoing = new PacketStatusMessage("spell.uraltezauber.invoke_weather.%s");
        ByteBuf buffer = Unpooled.buffer();
        outgoing.toBytes(buffer);

        PacketStatusMessage incoming = new PacketStatusMessage();
        incoming.fromBytes(buffer);

        assertNull(incoming.validatedTranslationKey());
    }
}
