package org.fentanylsolutions.uraltezauber.common.network;

import org.fentanylsolutions.uraltezauber.UralteZauber;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public final class PacketServerHello implements IMessage {

    private int protocolVersion;
    private String spellDataHash;

    @SuppressWarnings("unused")
    public PacketServerHello() {}

    PacketServerHello(int protocolVersion, String spellDataHash) {
        this.protocolVersion = protocolVersion;
        this.spellDataHash = spellDataHash;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        protocolVersion = buffer.readInt();
        spellDataHash = ByteBufUtils.readUTF8String(buffer);
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(protocolVersion);
        ByteBufUtils.writeUTF8String(buffer, spellDataHash);
    }

    public static final class Handler implements IMessageHandler<PacketServerHello, IMessage> {

        @Override
        public IMessage onMessage(PacketServerHello message, MessageContext context) {
            UralteZauber.proxy.handleServerHello(message.protocolVersion, message.spellDataHash);
            return null;
        }
    }
}
