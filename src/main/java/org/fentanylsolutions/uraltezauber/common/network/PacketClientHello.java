package org.fentanylsolutions.uraltezauber.common.network;

import org.fentanylsolutions.uraltezauber.api.spell.SpellSnapshot;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public final class PacketClientHello implements IMessage {

    private int protocolVersion;
    private String spellDataHash;

    @SuppressWarnings("unused")
    public PacketClientHello() {}

    PacketClientHello(int protocolVersion, String spellDataHash) {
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

    public static final class Handler implements IMessageHandler<PacketClientHello, IMessage> {

        @Override
        public IMessage onMessage(PacketClientHello message, MessageContext context) {
            SpellSnapshot serverSnapshot = SpellDataManager.current();
            String rejection = NetworkProtocol
                .rejectionReason(message.protocolVersion, message.spellDataHash, serverSnapshot.getHash());
            if (rejection != null) {
                context.getServerHandler()
                    .kickPlayerFromServer(rejection);
            }
            return null;
        }
    }
}
