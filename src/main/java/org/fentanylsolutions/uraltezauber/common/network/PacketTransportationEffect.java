package org.fentanylsolutions.uraltezauber.common.network;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.transportation.TransportationDestination;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public final class PacketTransportationEffect implements IMessage {

    private int protocolVersion;
    private int x;
    private int y;
    private int z;
    private int dismountEntityId;

    @SuppressWarnings("unused")
    public PacketTransportationEffect() {}

    PacketTransportationEffect(TransportationDestination destination, int dismountEntityId) {
        protocolVersion = NetworkProtocol.VERSION;
        x = destination.getX();
        y = destination.getY();
        z = destination.getZ();
        this.dismountEntityId = dismountEntityId;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        protocolVersion = buffer.readInt();
        x = buffer.readInt();
        y = buffer.readInt();
        z = buffer.readInt();
        dismountEntityId = buffer.readInt();
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(protocolVersion);
        buffer.writeInt(x);
        buffer.writeInt(y);
        buffer.writeInt(z);
        buffer.writeInt(dismountEntityId);
    }

    boolean isValid() {
        return protocolVersion == NetworkProtocol.VERSION && TransportationDestination.isValid(x, y, z)
            && dismountEntityId >= -1;
    }

    int x() {
        return x;
    }

    int y() {
        return y;
    }

    int z() {
        return z;
    }

    int dismountEntityId() {
        return dismountEntityId;
    }

    public static final class Handler implements IMessageHandler<PacketTransportationEffect, IMessage> {

        @Override
        public IMessage onMessage(PacketTransportationEffect message, MessageContext context) {
            if (message.isValid()) {
                UralteZauber.proxy
                    .handleTransportationEffect(message.x(), message.y(), message.z(), message.dismountEntityId());
            }
            return null;
        }
    }
}
