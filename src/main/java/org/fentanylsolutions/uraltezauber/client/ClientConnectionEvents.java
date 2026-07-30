package org.fentanylsolutions.uraltezauber.client;

import org.fentanylsolutions.uraltezauber.client.audio.ContinuousSpellSounds;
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
        ContinuousSpellSounds.INSTANCE.clear();
        SpellGlyphData.clearClientSync();
    }

    private ClientConnectionEvents() {}
}
