package industries.angelic.uraltezauber.common.network;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.common.wand.WandMaterial;
import io.netty.buffer.ByteBuf;

public final class PacketServerHello implements IMessage {

    private int protocolVersion;
    private String spellDataHash;
    private String materials;

    @SuppressWarnings("unused")
    public PacketServerHello() {}

    PacketServerHello(int protocolVersion, String spellDataHash) {
        this.protocolVersion = protocolVersion;
        this.spellDataHash = spellDataHash;
        materials = WandMaterial.snapshot();
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        protocolVersion = buffer.readInt();
        spellDataHash = ByteBufUtils.readUTF8String(buffer);
        materials = buffer.isReadable() ? ByteBufUtils.readUTF8String(buffer) : null;
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(protocolVersion);
        ByteBufUtils.writeUTF8String(buffer, spellDataHash);
        if (materials != null) ByteBufUtils.writeUTF8String(buffer, materials);
    }

    public static final class Handler implements IMessageHandler<PacketServerHello, IMessage> {

        @Override
        public IMessage onMessage(PacketServerHello message, MessageContext context) {
            if (message.protocolVersion == NetworkProtocol.VERSION) WandMaterial.remote(message.materials);
            UralteZauber.proxy.handleServerHello(message.protocolVersion, message.spellDataHash);
            return null;
        }
    }
}
