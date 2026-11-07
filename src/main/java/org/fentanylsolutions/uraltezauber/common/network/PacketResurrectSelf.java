package org.fentanylsolutions.uraltezauber.common.network;

import org.fentanylsolutions.uraltezauber.common.item.AmuletResurrection;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** No client-supplied player, wand, cost or destination. All eligibility is rechecked on the server. */
public final class PacketResurrectSelf implements IMessage {

    private int version = NetworkProtocol.VERSION;

    @Override
    public void fromBytes(ByteBuf buffer) {
        version = buffer.readInt();
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(version);
    }

    public static final class Handler implements IMessageHandler<PacketResurrectSelf, IMessage> {

        @Override
        public IMessage onMessage(PacketResurrectSelf message, MessageContext context) {
            if (message.version == NetworkProtocol.VERSION) {
                var player = context.getServerHandler().playerEntity;
                UralteZauberNetwork.enqueueServerTask(() -> AmuletResurrection.request(player));
            }
            return null;
        }
    }
}
