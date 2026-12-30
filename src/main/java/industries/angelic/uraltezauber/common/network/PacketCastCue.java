package industries.angelic.uraltezauber.common.network;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import industries.angelic.uraltezauber.UralteZauber;
import io.netty.buffer.ByteBuf;

/** What became of a channelled cast that went wrong, which the caster's HUD then shows. */
public final class PacketCastCue implements IMessage {

    public enum Cue {
        /** Refused: the shape takes more each tick than the mage can push. */
        OUTFLUX,
        /** Refused: the cast takes more than the reserve holds. */
        RESERVE,
        /** Misfired: the mana is spent and the spell fizzles out. */
        FIZZLE,
        /** Its target resisted what it was aimed to do: a hold too strong to break, a creature immune to it. */
        RESISTED
    }

    private int protocolVersion;
    private Cue cue;

    @SuppressWarnings("unused")
    public PacketCastCue() {}

    PacketCastCue(Cue cue) {
        protocolVersion = NetworkProtocol.VERSION;
        this.cue = cue;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        protocolVersion = buffer.readInt();
        int index = buffer.readByte();
        cue = index >= 0 && index < Cue.values().length ? Cue.values()[index] : null;
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(protocolVersion);
        buffer.writeByte(cue.ordinal());
    }

    public static final class Handler implements IMessageHandler<PacketCastCue, IMessage> {

        @Override
        public IMessage onMessage(PacketCastCue message, MessageContext context) {
            if (message.protocolVersion == NetworkProtocol.VERSION && message.cue != null)
                UralteZauber.proxy.handleCastCue(message.cue);
            return null;
        }
    }
}
