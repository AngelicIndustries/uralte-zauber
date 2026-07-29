package org.fentanylsolutions.uraltezauber.common.network;

import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public final class PacketContinuousCastState implements IMessage {

    private int protocolVersion;
    private int casterEntityId;
    private String spellId;
    private boolean casting;

    @SuppressWarnings("unused")
    public PacketContinuousCastState() {}

    PacketContinuousCastState(int casterEntityId, ResourceLocation spellId, boolean casting) {
        protocolVersion = NetworkProtocol.VERSION;
        this.casterEntityId = casterEntityId;
        this.spellId = spellId.toString();
        this.casting = casting;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        protocolVersion = buffer.readInt();
        casterEntityId = buffer.readInt();
        spellId = ByteBufUtils.readUTF8String(buffer);
        casting = buffer.readBoolean();
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(protocolVersion);
        buffer.writeInt(casterEntityId);
        ByteBufUtils.writeUTF8String(buffer, spellId);
        buffer.writeBoolean(casting);
    }

    ResourceLocation validatedSpellId() {
        if (protocolVersion != NetworkProtocol.VERSION || casterEntityId < 0
            || spellId == null
            || spellId.length() > 128) {
            return null;
        }
        try {
            return SpellIds.parse(spellId);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    int casterEntityId() {
        return casterEntityId;
    }

    boolean isCasting() {
        return casting;
    }

    public static final class Handler implements IMessageHandler<PacketContinuousCastState, IMessage> {

        @Override
        public IMessage onMessage(PacketContinuousCastState message, MessageContext context) {
            ResourceLocation id = message.validatedSpellId();
            if (id != null) {
                UralteZauber.proxy.handleContinuousCastState(message.casterEntityId(), id, message.isCasting());
            }
            return null;
        }
    }
}
