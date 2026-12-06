package industries.angelic.uraltezauber.common.network;

import java.util.Locale;
import java.util.Objects;

import industries.angelic.uraltezauber.UralteZauber;

public final class NetworkProtocol {

    public static final int VERSION = 53;

    static final int SERVER_HELLO_PACKET_ID = 0;
    static final int CLIENT_HELLO_PACKET_ID = 1;
    static final int CAST_HELD_WAND_PACKET_ID = 2;
    static final int CYCLE_HELD_WAND_PACKET_ID = 3;
    static final int PLAYER_SPELL_DATA_PACKET_ID = 32;
    static final int SPELL_GLYPH_DATA_PACKET_ID = 33;
    static final int SPELL_RAY_EFFECT_PACKET_ID = 64;
    static final int SPELL_ENTITY_EFFECT_PACKET_ID = 65;
    static final int CONTINUOUS_CAST_STATE_PACKET_ID = 66;
    static final int WAND_USE_STATE_PACKET_ID = 67;
    static final int BOMB_EFFECT_PACKET_ID = 68;
    static final int POSITIONAL_CONTINUOUS_CAST_STATE_PACKET_ID = 69;
    static final int TRANSPORTATION_EFFECT_PACKET_ID = 70;
    static final int FROZEN_ENTITY_STATE_PACKET_ID = 71;
    static final int CLAIRVOYANCE_PATH_PACKET_ID = 72;
    static final int SPELL_AREA_EFFECT_PACKET_ID = 73;
    static final int STATUS_MESSAGE_PACKET_ID = 74;
    static final int CHARGE_STATE_PACKET_ID = 75;
    static final int CONTAINMENT_ANCHOR_PACKET_ID = 76;
    static final int TIME_DILATION_PACKET_ID = 77;
    static final int POSSESSION_STATE_PACKET_ID = 78;
    static final int POSSESSION_INPUT_PACKET_ID = 79;
    static final int ARCANE_LOCK_STATE_PACKET_ID = 80;
    static final int MOBILE_ARCANE_LOCK_PACKET_ID = 81;
    static final int POSSESSION_MOTION_PACKET_ID = 82;
    static final int RESURRECTION_STATUS_PACKET_ID = 83;
    static final int RESURRECT_SELF_PACKET_ID = 84;
    static final int RIFT_CORES_PACKET_ID = 85;
    static final int MAGIC_STATS_PACKET_ID = 86;
    static final int CHANNEL_CAST_PACKET_ID = 87;
    static final int MAGIC_COMMAND_PACKET_ID = 88;
    static final int OPEN_MAGIC_EDITOR_PACKET_ID = 89;
    static final int MAGIC_PRESENCE_PACKET_ID = 90;
    static final int CAST_CUE_PACKET_ID = 91;
    static final int SUSTAINED_CASTS_PACKET_ID = 92;
    static final int DISPEL_LOOKED_PACKET_ID = 93;

    private static final int SHA_256_HEX_LENGTH = 64;

    public static String rejectionReason(int remoteVersion, String remoteSpellDataHash, String localSpellDataHash) {
        Objects.requireNonNull(localSpellDataHash, "localSpellDataHash");
        if (remoteVersion != VERSION) {
            return String.format(
                Locale.ROOT,
                "%s network protocol mismatch (expected: %d, received: %d).",
                UralteZauber.MODNAME,
                VERSION,
                remoteVersion);
        }
        if (!isSha256(remoteSpellDataHash)) {
            return UralteZauber.MODNAME + " received a malformed spell-data hash.";
        }
        if (!remoteSpellDataHash.equals(localSpellDataHash)) {
            return String.format(
                Locale.ROOT,
                "%s spell data does not match (expected: %s, received: %s).",
                UralteZauber.MODNAME,
                localSpellDataHash,
                remoteSpellDataHash);
        }
        return null;
    }

    private static boolean isSha256(String hash) {
        if (hash == null || hash.length() != SHA_256_HEX_LENGTH) {
            return false;
        }
        for (int index = 0; index < hash.length(); index++) {
            char character = hash.charAt(index);
            if (!(character >= '0' && character <= '9') && !(character >= 'a' && character <= 'f')) {
                return false;
            }
        }
        return true;
    }

    private NetworkProtocol() {}
}
