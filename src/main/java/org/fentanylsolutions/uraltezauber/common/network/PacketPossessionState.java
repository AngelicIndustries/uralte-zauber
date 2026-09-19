package org.fentanylsolutions.uraltezauber.common.network;

import org.fentanylsolutions.uraltezauber.UralteZauber;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public final class PacketPossessionState implements IMessage {

    private int dimension, player, body;
    private boolean valid;

    public PacketPossessionState() {}

    PacketPossessionState(int dimension, int player, int body) {
        this.dimension = dimension;
        this.player = player;
        this.body = body;
        valid = true;
    }

    @Override
    public void toBytes(ByteBuf b) {
        b.writeInt(dimension);
        b.writeInt(player);
        b.writeInt(body);
    }

    @Override
    public void fromBytes(ByteBuf b) {
        valid = false;
        if (b.readableBytes() != 12) return;
        dimension = b.readInt();
        player = b.readInt();
        body = b.readInt();
        valid = player >= 0 && body >= -1 && body != player;
    }

    boolean valid() {
        return valid;
    }

    public static final class Handler implements IMessageHandler<PacketPossessionState, IMessage> {

        @Override
        public IMessage onMessage(PacketPossessionState message, MessageContext context) {
            if (message.valid)
                UralteZauber.proxy.handlePossessionState(message.dimension, message.player, message.body);
            return null;
        }
    }
}
