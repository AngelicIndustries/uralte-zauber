package org.fentanylsolutions.uraltezauber.common.network;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class NetworkProtocolTest {

    private static final String HASH = "05d99e0f126ad5ed622013b0b23256ca783b0068f78c3208972d2045a5d43a3c";

    @Test
    public void acceptsMatchingProtocolAndSpellData() {
        assertNull(NetworkProtocol.rejectionReason(NetworkProtocol.VERSION, HASH, HASH));
    }

    @Test
    public void rejectsProtocolMismatch() {
        assertNotNull(NetworkProtocol.rejectionReason(NetworkProtocol.VERSION + 1, HASH, HASH));
    }

    @Test
    public void rejectsSpellDataMismatch() {
        String otherHash = "15d99e0f126ad5ed622013b0b23256ca783b0068f78c3208972d2045a5d43a3c";
        assertNotNull(NetworkProtocol.rejectionReason(NetworkProtocol.VERSION, otherHash, HASH));
    }

    @Test
    public void rejectsMalformedHashes() {
        assertNotNull(NetworkProtocol.rejectionReason(NetworkProtocol.VERSION, "", HASH));
        assertNotNull(NetworkProtocol.rejectionReason(NetworkProtocol.VERSION, HASH.toUpperCase(), HASH));
    }
}
