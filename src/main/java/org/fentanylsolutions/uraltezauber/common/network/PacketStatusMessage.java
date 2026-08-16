package org.fentanylsolutions.uraltezauber.common.network;

import org.fentanylsolutions.uraltezauber.UralteZauber;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** A translated transient message displayed above the hotbar. */
public final class PacketStatusMessage implements IMessage {

    private int protocolVersion;
    private String translationKey;

    @SuppressWarnings("unused")
    public PacketStatusMessage() {}

    PacketStatusMessage(String translationKey) {
        protocolVersion = NetworkProtocol.VERSION;
        this.translationKey = translationKey;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        protocolVersion = buffer.readInt();
        translationKey = ByteBufUtils.readUTF8String(buffer);
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(protocolVersion);
        ByteBufUtils.writeUTF8String(buffer, translationKey);
    }

    String validatedTranslationKey() {
        if (protocolVersion != NetworkProtocol.VERSION || translationKey == null
            || translationKey.isEmpty()
            || translationKey.length() > 128) {
            return null;
        }
        for (int index = 0; index < translationKey.length(); index++) {
            char character = translationKey.charAt(index);
            if (!(character >= 'a' && character <= 'z') && !(character >= '0' && character <= '9')
                && character != '.'
                && character != '_') {
                return null;
            }
        }
        return translationKey;
    }

    public static final class Handler implements IMessageHandler<PacketStatusMessage, IMessage> {

        @Override
        public IMessage onMessage(PacketStatusMessage message, MessageContext context) {
            String key = message.validatedTranslationKey();
            if (key != null) {
                UralteZauber.proxy.handleStatusMessage(key);
            }
            return null;
        }
    }
}
