package org.fentanylsolutions.uraltezauber.common.network;

import java.util.UUID;

import org.fentanylsolutions.uraltezauber.UralteZauber;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Compact client sync for an Arcane-Locked mobile chest entity. */
public final class PacketMobileArcaneLock implements IMessage {

    private int protocolVersion;
    private int dimension;
    private int entityId;
    private long uuidMost;
    private long uuidLeast;
    private int action;

    public PacketMobileArcaneLock() {}

    public PacketMobileArcaneLock(int dimension, int entityId, UUID uuid, boolean locked) {
        this(dimension, entityId, uuid, locked ? 1 : 0);
    }

    public PacketMobileArcaneLock(int dimension, int entityId, UUID uuid, int action) {
        protocolVersion = NetworkProtocol.VERSION;
        this.dimension = dimension;
        this.entityId = entityId;
        this.uuidMost = uuid == null ? 0L : uuid.getMostSignificantBits();
        this.uuidLeast = uuid == null ? 0L : uuid.getLeastSignificantBits();
        this.action = action;
    }

    public UUID uuid() {
        return new UUID(uuidMost, uuidLeast);
    }

    public int dimension() {
        return dimension;
    }

    public int entityId() {
        return entityId;
    }

    public int action() {
        return action;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        protocolVersion = buffer.readInt();
        dimension = buffer.readInt();
        entityId = buffer.readInt();
        uuidMost = buffer.readLong();
        uuidLeast = buffer.readLong();
        action = buffer.readUnsignedByte();
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(protocolVersion);
        buffer.writeInt(dimension);
        buffer.writeInt(entityId);
        buffer.writeLong(uuidMost);
        buffer.writeLong(uuidLeast);
        buffer.writeByte(action);
    }

    private boolean valid() {
        return protocolVersion == NetworkProtocol.VERSION && entityId >= 0 && action >= 0 && action <= 6;
    }

    public static final class Handler implements IMessageHandler<PacketMobileArcaneLock, IMessage> {

        @Override
        public IMessage onMessage(PacketMobileArcaneLock message, MessageContext context) {
            if (message.valid()) UralteZauber.proxy
                .handleMobileArcaneLock(message.dimension, message.entityId, message.uuid(), message.action);
            return null;
        }
    }
}
