package org.fentanylsolutions.uraltezauber.client;

import org.fentanylsolutions.uraltezauber.common.world.SpellGlyphData;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class ClientConnectionEvents {

    public static final ClientConnectionEvents INSTANCE = new ClientConnectionEvents();

    @SubscribeEvent
    public void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        SpellGlyphData.clearClientSync();
    }

    private ClientConnectionEvents() {}
}
