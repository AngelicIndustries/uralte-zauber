package org.fentanylsolutions.uraltezauber.common.network;

import org.fentanylsolutions.uraltezauber.UralteZauber;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Lights up nearby Dimensional Doors rift cores for the player, after a rift spell found no rift. */
public final class PacketRiftCores implements IMessage {

    private int version = NetworkProtocol.VERSION;

    @Override
    public void fromBytes(ByteBuf buffer) {
        version = buffer.readInt();
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(version);
    }

    public static final class Handler implements IMessageHandler<PacketRiftCores, IMessage> {

        @Override
        public IMessage onMessage(PacketRiftCores message, MessageContext context) {
            if (message.version == NetworkProtocol.VERSION) {
                UralteZauber.proxy.handleRiftCores();
            }
            return null;
        }
    }
}
