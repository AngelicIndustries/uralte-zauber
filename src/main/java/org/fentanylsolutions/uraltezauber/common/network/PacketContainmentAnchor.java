package org.fentanylsolutions.uraltezauber.common.network;

import org.fentanylsolutions.uraltezauber.UralteZauber;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public final class PacketContainmentAnchor implements IMessage {

    private int dimension;
    private double x, y, z;

    public PacketContainmentAnchor() {}

    PacketContainmentAnchor(int dimension, double x, double y, double z) {
        this.dimension = dimension;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    @Override
    public void toBytes(ByteBuf b) {
        b.writeInt(dimension);
        b.writeDouble(x);
        b.writeDouble(y);
        b.writeDouble(z);
    }

    @Override
    public void fromBytes(ByteBuf b) {
        dimension = b.readInt();
        x = b.readDouble();
        y = b.readDouble();
        z = b.readDouble();
    }

    boolean valid() {
        return Double.isFinite(x) && Double.isFinite(y)
            && Double.isFinite(z)
            && Math.abs(x) < 32000000
            && Math.abs(z) < 32000000
            && Math.abs(y) < 32000000;
    }

    public static final class Handler implements IMessageHandler<PacketContainmentAnchor, IMessage> {

        @Override
        public IMessage onMessage(PacketContainmentAnchor message, MessageContext context) {
            if (message.valid())
                UralteZauber.proxy.handleContainmentAnchor(message.dimension, message.x, message.y, message.z);
            return null;
        }
    }
}
