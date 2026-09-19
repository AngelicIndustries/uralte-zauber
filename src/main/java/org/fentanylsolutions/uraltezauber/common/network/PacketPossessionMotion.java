package org.fentanylsolutions.uraltezauber.common.network;

import net.minecraft.entity.EntityLiving;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.spell.PossessionMovement;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Server physics state and acknowledged input, sent only to the controller for prediction reconciliation. */
public final class PacketPossessionMotion implements IMessage {

    private int dimension, body, sequence;
    private PossessionMovement.Snapshot snapshot;
    private boolean valid;

    public PacketPossessionMotion() {}

    PacketPossessionMotion(EntityLiving entity, int sequence, PossessionMovement.State state) {
        dimension = entity.dimension;
        body = entity.getEntityId();
        this.sequence = sequence;
        snapshot = PossessionMovement.Snapshot.capture(entity, state);
    }

    @Override
    public void toBytes(ByteBuf b) {
        b.writeInt(dimension);
        b.writeInt(body);
        b.writeInt(sequence);
        b.writeDouble(snapshot.x());
        b.writeDouble(snapshot.y());
        b.writeDouble(snapshot.z());
        b.writeDouble(snapshot.mx());
        b.writeDouble(snapshot.my());
        b.writeDouble(snapshot.mz());
        b.writeBoolean(snapshot.grounded());
        b.writeBoolean(snapshot.collided());
        b.writeByte(snapshot.jumpCooldown());
        b.writeFloat(snapshot.fallDistance());
    }

    @Override
    public void fromBytes(ByteBuf b) {
        valid = false;
        if (b.readableBytes() != 67) return;
        dimension = b.readInt();
        body = b.readInt();
        sequence = b.readInt();
        snapshot = new PossessionMovement.Snapshot(
            b.readDouble(),
            b.readDouble(),
            b.readDouble(),
            b.readDouble(),
            b.readDouble(),
            b.readDouble(),
            b.readBoolean(),
            b.readBoolean(),
            b.readUnsignedByte(),
            b.readFloat());
        valid = body >= 0 && sequence >= 0
            && snapshot.jumpCooldown() <= 10
            && Double.isFinite(snapshot.x())
            && Double.isFinite(snapshot.y())
            && Double.isFinite(snapshot.z())
            && Double.isFinite(snapshot.mx())
            && Double.isFinite(snapshot.my())
            && Double.isFinite(snapshot.mz())
            && Float.isFinite(snapshot.fallDistance());
    }

    boolean valid() {
        return valid;
    }

    public static final class Handler implements IMessageHandler<PacketPossessionMotion, IMessage> {

        @Override
        public IMessage onMessage(PacketPossessionMotion message, MessageContext context) {
            if (message.valid) UralteZauber.proxy
                .handlePossessionMotion(message.dimension, message.body, message.sequence, message.snapshot);
            return null;
        }
    }
}
