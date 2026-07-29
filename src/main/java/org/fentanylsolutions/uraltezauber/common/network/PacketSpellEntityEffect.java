package org.fentanylsolutions.uraltezauber.common.network;

import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public final class PacketSpellEntityEffect implements IMessage {

    private int protocolVersion;
    private String effectId;
    private int entityId;

    @SuppressWarnings("unused")
    public PacketSpellEntityEffect() {}

    PacketSpellEntityEffect(ResourceLocation effectId, int entityId) {
        protocolVersion = NetworkProtocol.VERSION;
        this.effectId = effectId.toString();
        this.entityId = entityId;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        protocolVersion = buffer.readInt();
        effectId = ByteBufUtils.readUTF8String(buffer);
        entityId = buffer.readInt();
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(protocolVersion);
        ByteBufUtils.writeUTF8String(buffer, effectId);
        buffer.writeInt(entityId);
    }

    ResourceLocation validatedEffectId() {
        if (protocolVersion != NetworkProtocol.VERSION || effectId == null || effectId.length() > 128 || entityId < 0) {
            return null;
        }
        try {
            return SpellIds.parse(effectId);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    int entityId() {
        return entityId;
    }

    public static final class Handler implements IMessageHandler<PacketSpellEntityEffect, IMessage> {

        @Override
        public IMessage onMessage(PacketSpellEntityEffect message, MessageContext context) {
            ResourceLocation id = message.validatedEffectId();
            if (id != null) {
                UralteZauber.proxy.handleSpellEntityEffect(id, message.entityId());
            }
            return null;
        }
    }
}
