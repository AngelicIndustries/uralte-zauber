package org.fentanylsolutions.uraltezauber;

import net.minecraft.client.Minecraft;

import org.fentanylsolutions.uraltezauber.common.network.NetworkProtocol;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;

@SuppressWarnings("unused")
public class ClientProxy extends CommonProxy {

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
}
