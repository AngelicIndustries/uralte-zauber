package org.fentanylsolutions.uraltezauber.common.network;

import java.nio.charset.StandardCharsets;

import net.minecraft.entity.player.EntityPlayerMP;

import org.fentanylsolutions.uraltezauber.common.command.CommandMagic;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** An edit from the magic editor: {@code /uzmagic} arguments, carried out only if the player could type them. */
public final class PacketMagicCommand implements IMessage {

    private static final int MAX_ARGUMENTS = 6, MAX_LENGTH = 32;

    private int version = NetworkProtocol.VERSION;
    private String[] arguments = new String[0];

    @SuppressWarnings("unused")
    public PacketMagicCommand() {}

    PacketMagicCommand(String[] arguments) {
        this.arguments = arguments;
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(version);
        int count = Math.min(arguments.length, MAX_ARGUMENTS);
        buffer.writeByte(count);
        for (int i = 0; i < count; i++) {
            byte[] bytes = arguments[i].getBytes(StandardCharsets.UTF_8);
            int length = Math.min(bytes.length, MAX_LENGTH);
            buffer.writeByte(length);
            buffer.writeBytes(bytes, 0, length);
        }
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        version = buffer.readInt();
        if (version != NetworkProtocol.VERSION) return;
        int count = buffer.readUnsignedByte();
        if (count > MAX_ARGUMENTS) {
            version = -1;
            return;
        }
        arguments = new String[count];
        for (int i = 0; i < count; i++) {
            int length = buffer.readUnsignedByte();
            if (length > MAX_LENGTH) {
                version = -1;
                return;
            }
            byte[] bytes = new byte[length];
            buffer.readBytes(bytes);
            arguments[i] = new String(bytes, StandardCharsets.UTF_8);
        }
    }

    public static final class Handler implements IMessageHandler<PacketMagicCommand, IMessage> {

        @Override
        public IMessage onMessage(PacketMagicCommand message, MessageContext context) {
            if (message.version != NetworkProtocol.VERSION || message.arguments.length == 0) return null;
            EntityPlayerMP player = context.getServerHandler().playerEntity;
            UralteZauberNetwork.enqueueServerTask(() -> CommandMagic.runForEditor(player, message.arguments));
            return null;
        }
    }
}
