package org.fentanylsolutions.uraltezauber.common.network;

import org.fentanylsolutions.uraltezauber.UralteZauber;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Tells a client to open the magic editor, as {@code /uzmagic gui} asked. */
public final class PacketOpenMagicEditor implements IMessage {

    private int version = NetworkProtocol.VERSION;

    public PacketOpenMagicEditor() {}

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(version);
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        version = buffer.readInt();
    }

    public static final class Handler implements IMessageHandler<PacketOpenMagicEditor, IMessage> {

        @Override
        public IMessage onMessage(PacketOpenMagicEditor message, MessageContext context) {
            if (message.version == NetworkProtocol.VERSION) UralteZauber.proxy.openMagicEditor();
            return null;
        }
    }
}
