package org.fentanylsolutions.uraltezauber.common.network;

import java.util.UUID;

import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public final class PacketPositionalContinuousCastState implements IMessage {

    private static final int MAX_RESOURCE_ID_LENGTH = 128;

    private int protocolVersion;
    private long sessionMost;
    private long sessionLeast;
    private String spellId;
    private double x;
    private double y;
    private double z;
    private boolean casting;

    @SuppressWarnings("unused")
    public PacketPositionalContinuousCastState() {}

    PacketPositionalContinuousCastState(UUID sessionId, ResourceLocation spellId, double x, double y, double z,
        boolean casting) {
        protocolVersion = NetworkProtocol.VERSION;
        sessionMost = sessionId.getMostSignificantBits();
        sessionLeast = sessionId.getLeastSignificantBits();
        this.spellId = spellId.toString();
        this.x = x;
        this.y = y;
        this.z = z;
        this.casting = casting;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        protocolVersion = buffer.readInt();
        sessionMost = buffer.readLong();
        sessionLeast = buffer.readLong();
        spellId = ByteBufUtils.readUTF8String(buffer);
        x = buffer.readDouble();
        y = buffer.readDouble();
        z = buffer.readDouble();
        casting = buffer.readBoolean();
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(protocolVersion);
        buffer.writeLong(sessionMost);
        buffer.writeLong(sessionLeast);
        ByteBufUtils.writeUTF8String(buffer, spellId);
        buffer.writeDouble(x);
        buffer.writeDouble(y);
        buffer.writeDouble(z);
        buffer.writeBoolean(casting);
    }

    ResourceLocation validatedSpellId() {
        if (protocolVersion != NetworkProtocol.VERSION || spellId == null
            || spellId.length() > MAX_RESOURCE_ID_LENGTH
            || !Double.isFinite(x)
            || !Double.isFinite(y)
            || !Double.isFinite(z)) {
            return null;
        }
        try {
            return SpellIds.parse(spellId);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    UUID sessionId() {
        return new UUID(sessionMost, sessionLeast);
    }

    double x() {
        return x;
    }

    double y() {
        return y;
    }

    double z() {
        return z;
    }

    boolean isCasting() {
        return casting;
    }

    public static final class Handler implements IMessageHandler<PacketPositionalContinuousCastState, IMessage> {

        @Override
        public IMessage onMessage(PacketPositionalContinuousCastState message, MessageContext context) {
            ResourceLocation id = message.validatedSpellId();
            if (id != null) {
                UralteZauber.proxy.handlePositionalContinuousCastState(
                    message.sessionId(),
                    id,
                    message.x(),
                    message.y(),
                    message.z(),
                    message.isCasting());
            }
            return null;
        }
    }
}
