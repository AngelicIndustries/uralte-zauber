package org.fentanylsolutions.uraltezauber.common.network;

import org.fentanylsolutions.uraltezauber.UralteZauber;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Server-authoritative visual state for one arcane-locked block position. */
public final class PacketArcaneLockState implements IMessage {

    private int protocolVersion;
    private int dimension, x, y, z;
    /** 0/1 = silent state sync, 2 = denial pulse, 3/4 = locking/unlocking cast with animation. */
    private int action;

    public PacketArcaneLockState() {}

    public PacketArcaneLockState(int dimension, int x, int y, int z, boolean locked) {
        protocolVersion = NetworkProtocol.VERSION;
        this.dimension = dimension;
        this.x = x;
        this.y = y;
        this.z = z;
        this.action = locked ? 1 : 0;
    }

    public PacketArcaneLockState(int dimension, int x, int y, int z, int action) {
        protocolVersion = NetworkProtocol.VERSION;
        this.dimension = dimension;
        this.x = x;
        this.y = y;
        this.z = z;
        this.action = action;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        protocolVersion = buffer.readInt();
        dimension = buffer.readInt();
        x = buffer.readInt();
        y = buffer.readInt();
        z = buffer.readInt();
        action = buffer.readUnsignedByte();
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(protocolVersion);
        buffer.writeInt(dimension);
        buffer.writeInt(x);
        buffer.writeInt(y);
        buffer.writeInt(z);
        buffer.writeByte(action);
    }

    private boolean valid() {
        return protocolVersion == NetworkProtocol.VERSION && y >= 0 && y < 256 && action >= 0 && action <= 4;
    }

    public static final class Handler implements IMessageHandler<PacketArcaneLockState, IMessage> {

        @Override
        public IMessage onMessage(PacketArcaneLockState message, MessageContext context) {
            if (message.valid()) {
                if (message.action >= 3) UralteZauber.proxy.handleArcaneLockTransition(
                    message.dimension,
                    message.x,
                    message.y,
                    message.z,
                    message.action == 3);
                else if (message.action == 2)
                    UralteZauber.proxy.handleArcaneLockPulse(message.dimension, message.x, message.y, message.z);
                else UralteZauber.proxy
                    .handleArcaneLockState(message.dimension, message.x, message.y, message.z, message.action == 1);
            }
            return null;
        }
    }
}
