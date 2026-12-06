package industries.angelic.uraltezauber.common.network;

import net.minecraft.entity.player.EntityPlayerMP;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import industries.angelic.uraltezauber.common.magic.SustainedCasts;
import io.netty.buffer.ByteBuf;

/** A sneaking click at a sustained spell the player looks at, an entity or a block, to let it go. */
public final class PacketDispelLooked implements IMessage {

    private int version = NetworkProtocol.VERSION;
    private boolean block;
    private int entityId, x, y, z;

    @SuppressWarnings("unused")
    public PacketDispelLooked() {}

    static PacketDispelLooked entity(int entityId) {
        PacketDispelLooked packet = new PacketDispelLooked();
        packet.entityId = entityId;
        return packet;
    }

    static PacketDispelLooked block(int x, int y, int z) {
        PacketDispelLooked packet = new PacketDispelLooked();
        packet.block = true;
        packet.x = x;
        packet.y = y;
        packet.z = z;
        return packet;
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(version);
        buffer.writeBoolean(block);
        if (block) {
            buffer.writeInt(x);
            buffer.writeInt(y);
            buffer.writeInt(z);
        } else buffer.writeInt(entityId);
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        version = buffer.readInt();
        if (version != NetworkProtocol.VERSION) return;
        block = buffer.readBoolean();
        if (block) {
            x = buffer.readInt();
            y = buffer.readInt();
            z = buffer.readInt();
        } else entityId = buffer.readInt();
    }

    public static final class Handler implements IMessageHandler<PacketDispelLooked, IMessage> {

        @Override
        public IMessage onMessage(PacketDispelLooked message, MessageContext context) {
            if (message.version != NetworkProtocol.VERSION) return null;
            EntityPlayerMP player = context.getServerHandler().playerEntity;
            UralteZauberNetwork.enqueueServerTask(() -> {
                Object target = message.block ? player.worldObj.blockExists(message.x, message.y, message.z)
                    ? player.worldObj.getTileEntity(message.x, message.y, message.z)
                    : null : player.worldObj.getEntityByID(message.entityId);
                SustainedCasts.dispelLooked(player, target);
            });
            return null;
        }
    }
}
