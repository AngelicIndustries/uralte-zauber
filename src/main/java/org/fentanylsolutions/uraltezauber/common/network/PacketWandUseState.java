package org.fentanylsolutions.uraltezauber.common.network;

import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/**
 * Transient acknowledgement of the local player's server-authoritative
 * held-wand lifecycle. This deliberately does not use persisted player data.
 */
public final class PacketWandUseState implements IMessage {

    private int protocolVersion;
    private String spellId;
    private int chargeTicks;
    private boolean active;

    @SuppressWarnings("unused")
    public PacketWandUseState() {}

    PacketWandUseState(ResourceLocation spellId, int chargeTicks, boolean active) {
        protocolVersion = NetworkProtocol.VERSION;
        this.spellId = spellId.toString();
        this.chargeTicks = chargeTicks;
        this.active = active;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        protocolVersion = buffer.readInt();
        spellId = ByteBufUtils.readUTF8String(buffer);
        chargeTicks = buffer.readInt();
        active = buffer.readBoolean();
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(protocolVersion);
        ByteBufUtils.writeUTF8String(buffer, spellId);
        buffer.writeInt(chargeTicks);
        buffer.writeBoolean(active);
    }

    ResourceLocation validatedSpellId() {
        if (protocolVersion != NetworkProtocol.VERSION || spellId == null
            || spellId.length() > 128
            || chargeTicks < 0
            || chargeTicks > 72_000) {
            return null;
        }
        try {
            return SpellIds.parse(spellId);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    int chargeTicks() {
        return chargeTicks;
    }

    boolean isActive() {
        return active;
    }

    public static final class Handler implements IMessageHandler<PacketWandUseState, IMessage> {

        @Override
        public IMessage onMessage(PacketWandUseState message, MessageContext context) {
            ResourceLocation id = message.validatedSpellId();
            if (id != null) {
                UralteZauber.proxy.handleWandUseState(id, message.chargeTicks(), message.isActive());
            }
            return null;
        }
    }
}
