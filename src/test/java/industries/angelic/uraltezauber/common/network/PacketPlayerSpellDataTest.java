package industries.angelic.uraltezauber.common.network;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import org.junit.Test;

import industries.angelic.uraltezauber.common.player.PlayerSpellData;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class PacketPlayerSpellDataTest {

    @Test
    public void packetRoundTripIncludesProtocolAndVersionedData() {
        PacketPlayerSpellData encoded = new PacketPlayerSpellData(new PlayerSpellData());
        ByteBuf buffer = Unpooled.buffer();
        encoded.toBytes(buffer);

        PacketPlayerSpellData decoded = new PacketPlayerSpellData();
        decoded.fromBytes(buffer);

        assertEquals(NetworkProtocol.VERSION, decoded.getProtocolVersion());
        assertNotNull(decoded.getData());
        assertEquals(
            PlayerSpellData.DATA_VERSION,
            decoded.getData()
                .getInteger("version"));
    }
}
