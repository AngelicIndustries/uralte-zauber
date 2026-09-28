package org.fentanylsolutions.uraltezauber.common.network;

import org.fentanylsolutions.uraltezauber.common.spell.Possession;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** No client-selected target or position; control applies only to the sender's authorized live session. */
public final class PacketPossessionInput implements IMessage {

    private float forward, strafe, yaw, pitch;
    private int flags, sequence;
    private boolean valid;

    public PacketPossessionInput() {}

    PacketPossessionInput(float forward, float strafe, float yaw, float pitch, int flags, int sequence) {
        this.forward = forward;
        this.strafe = strafe;
        this.yaw = yaw;
        this.pitch = pitch;
        this.flags = flags;
        this.sequence = sequence;
        valid = true;
    }

    @Override
    public void toBytes(ByteBuf b) {
        b.writeFloat(forward);
        b.writeFloat(strafe);
        b.writeFloat(yaw);
        b.writeFloat(pitch);
        b.writeByte(flags);
        b.writeInt(sequence);
    }

    @Override
    public void fromBytes(ByteBuf b) {
        valid = false;
        if (b.readableBytes() != 21) return;
        forward = b.readFloat();
        strafe = b.readFloat();
        yaw = b.readFloat();
        pitch = b.readFloat();
        flags = b.readUnsignedByte();
        sequence = b.readInt();
        valid = Float.isFinite(forward) && Float.isFinite(strafe)
            && Float.isFinite(yaw)
            && Float.isFinite(pitch)
            && Math.abs(forward) <= 1
            && Math.abs(strafe) <= 1
            && Math.abs(yaw) <= 1e8
            && Math.abs(pitch) <= 90
            && flags <= 63
            && sequence > 0;
    }

    boolean valid() {
        return valid;
    }

    public static final class Handler implements IMessageHandler<PacketPossessionInput, IMessage> {

        @Override
        public IMessage onMessage(PacketPossessionInput message, MessageContext context) {
            if (!message.valid) return null;
            var player = context.getServerHandler().playerEntity;
            UralteZauberNetwork.enqueueServerTask(
                () -> Possession.input(
                    player,
                    message.forward,
                    message.strafe,
                    message.yaw,
                    message.pitch,
                    message.flags,
                    message.sequence));
            return null;
        }
    }
}
