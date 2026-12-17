package industries.angelic.uraltezauber.client;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.client.audio.ContinuousSpellSounds;
import industries.angelic.uraltezauber.common.world.SpellGlyphData;

@SideOnly(Side.CLIENT)
public final class ClientConnectionEvents {

    public static final ClientConnectionEvents INSTANCE = new ClientConnectionEvents();

    @SubscribeEvent
    public void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        ContinuousSpellSounds.INSTANCE.clear();
        SpellGlyphData.clearClientSync();
        industries.angelic.uraltezauber.common.wand.WandMaterial.remote(null);
    }

    private ClientConnectionEvents() {}
}
