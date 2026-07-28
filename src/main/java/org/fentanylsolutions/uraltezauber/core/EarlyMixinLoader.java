package org.fentanylsolutions.uraltezauber.core;

import java.util.Collections;
import java.util.List;
import java.util.Set;

import org.fentanylsolutions.fentlib.core.FentEarlyMixinLoader;
import org.fentanylsolutions.uraltezauber.UralteZauber;

import cpw.mods.fml.relauncher.FMLLaunchHandler;
import cpw.mods.fml.relauncher.IFMLLoadingPlugin;

@SuppressWarnings("unused")
@IFMLLoadingPlugin.MCVersion("1.7.10")
public class EarlyMixinLoader extends FentEarlyMixinLoader {

    @Override
    public String getMixinConfig() {
        return "mixins." + UralteZauber.MODID + ".early.json";
    }

    @Override
    public List<String> getMixins(Set<String> loadedCoreMods) {
        return FMLLaunchHandler.side()
            .isClient() ? Collections.singletonList("MixinRenderItem") : Collections.emptyList();
    }
}
