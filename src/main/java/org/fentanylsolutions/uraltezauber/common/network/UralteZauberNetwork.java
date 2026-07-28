package org.fentanylsolutions.uraltezauber.common.network;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.player.PlayerSpellData;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;

public final class UralteZauberNetwork {

    private static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel(UralteZauber.MODID);

    private static boolean initialized;

    public static void init() {
        if (initialized) {
            throw new IllegalStateException("Uralte Zauber network is already initialized");
        }
        initialized = true;
        CHANNEL.registerMessage(
            PacketServerHello.Handler.class,
            PacketServerHello.class,
            NetworkProtocol.SERVER_HELLO_PACKET_ID,
            Side.CLIENT);
        CHANNEL.registerMessage(
            PacketClientHello.Handler.class,
            PacketClientHello.class,
            NetworkProtocol.CLIENT_HELLO_PACKET_ID,
            Side.SERVER);
        CHANNEL.registerMessage(
            PacketPlayerSpellData.Handler.class,
            PacketPlayerSpellData.class,
            NetworkProtocol.PLAYER_SPELL_DATA_PACKET_ID,
            Side.CLIENT);
        FMLCommonHandler.instance()
            .bus()
            .register(new UralteZauberNetwork());
    }

    public static void sendClientHello(String spellDataHash) {
        CHANNEL.sendToServer(new PacketClientHello(NetworkProtocol.VERSION, spellDataHash));
    }

    public static void syncPlayerData(EntityPlayer player) {
        if (!(player instanceof EntityPlayerMP) || player.worldObj == null || player.worldObj.isRemote) {
            return;
        }
        PlayerSpellData data = PlayerSpellData.get(player);
        if (data != null) {
            CHANNEL.sendTo(new PacketPlayerSpellData(data), (EntityPlayerMP) player);
        }
    }

    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP player) {
            CHANNEL.sendTo(
                new PacketServerHello(
                    NetworkProtocol.VERSION,
                    SpellDataManager.current()
                        .getHash()),
                player);
        }
    }

    private UralteZauberNetwork() {}
}
