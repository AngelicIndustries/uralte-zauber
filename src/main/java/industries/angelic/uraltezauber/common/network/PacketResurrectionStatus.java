package industries.angelic.uraltezauber.common.network;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import industries.angelic.uraltezauber.UralteZauber;
import io.netty.buffer.ByteBuf;

public final class PacketResurrectionStatus implements IMessage {

    private int version, entityId, remaining;

    public PacketResurrectionStatus() {}

    PacketResurrectionStatus(int entityId, int remaining) {
        version = NetworkProtocol.VERSION;
        this.entityId = entityId;
        this.remaining = remaining;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        version = buffer.readInt();
        entityId = buffer.readInt();
        remaining = buffer.readInt();
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(version);
        buffer.writeInt(entityId);
        buffer.writeInt(remaining);
    }

    public static final class Handler implements IMessageHandler<PacketResurrectionStatus, IMessage> {

        @Override
        public IMessage onMessage(PacketResurrectionStatus message, MessageContext context) {
            if (message.version == NetworkProtocol.VERSION && message.remaining >= -1)
                UralteZauber.proxy.handleResurrectionStatus(message.entityId, message.remaining);
            return null;
        }
    }
}
