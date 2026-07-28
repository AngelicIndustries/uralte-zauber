package org.fentanylsolutions.uraltezauber;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.client.input.WandControls;
import org.fentanylsolutions.uraltezauber.client.render.TileEntityArcaneWorkbenchRenderer;
import org.fentanylsolutions.uraltezauber.common.network.NetworkProtocol;
import org.fentanylsolutions.uraltezauber.common.network.PacketPlayerSpellData;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.player.PlayerSpellData;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.tile.TileEntityArcaneWorkbench;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.common.event.FMLInitializationEvent;

@SuppressWarnings("unused")
public class ClientProxy extends CommonProxy {

    @Override
    public void init(FMLInitializationEvent event) {
        super.init(event);
        WandControls.init();
        ClientRegistry
            .bindTileEntitySpecialRenderer(TileEntityArcaneWorkbench.class, new TileEntityArcaneWorkbenchRenderer());
    }

    @Override
    public void handleServerHello(int protocolVersion, String spellDataHash) {
        Minecraft.getMinecraft()
            .func_152344_a(() -> {
                String clientHash = SpellDataManager.current()
                    .getHash();
                String rejection = NetworkProtocol.rejectionReason(protocolVersion, spellDataHash, clientHash);
                if (rejection != null) {
                    UralteZauber.LOG.error(rejection);
                }
                UralteZauberNetwork.sendClientHello(clientHash);
            });
    }

    @Override
    public void handlePlayerSpellData(PacketPlayerSpellData message) {
        Minecraft.getMinecraft()
            .func_152344_a(() -> {
                if (message.getProtocolVersion() != NetworkProtocol.VERSION) {
                    UralteZauber.LOG
                        .error("Ignoring player spell data for incompatible protocol {}", message.getProtocolVersion());
                    return;
                }
                EntityPlayer player = Minecraft.getMinecraft().thePlayer;
                if (player != null) {
                    PlayerSpellData.getOrCreate(player)
                        .readSyncData(message.getData(), SpellDataManager.current());
                }
            });
    }

    @Override
    public void playWorkbenchFeedback(float pitch) {
        Minecraft.getMinecraft()
            .getSoundHandler()
            .playSound(
                PositionedSoundRecord.func_147674_a(
                    new ResourceLocation(UralteZauber.MODID, "block.arcane_workbench.bind_spell"),
                    pitch));
    }
}
