package org.fentanylsolutions.uraltezauber.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.fentanylsolutions.uraltezauber.UralteZauber;

import com.gtnewhorizon.gtnhmixins.ILateMixinLoader;
import com.gtnewhorizon.gtnhmixins.LateMixin;

import cpw.mods.fml.relauncher.FMLLaunchHandler;
import cpw.mods.fml.relauncher.IFMLLoadingPlugin;

@SuppressWarnings("unused")
@LateMixin
@IFMLLoadingPlugin.MCVersion("1.7.10")
public class LateMixinLoader implements ILateMixinLoader {

    @Override
    public String getMixinConfig() {
        return "mixins." + UralteZauber.MODID + ".late.json";
    }

    @Override
    public List<String> getMixins(Set<String> loadedMods) {
        List<String> mixins = new ArrayList<>();
        if (loadedMods.contains("etfuturum")) {
            mixins.add("MixinEntityNewBoatTimeBubbleCollision");
            mixins.add("MixinEntityNewBoatWithChestMobileArcaneLock");
            mixins.add("MixinEntityNewBoatWithChestMobileArcaneLockDamage");
            if (FMLLaunchHandler.side()
                .isClient()) mixins.add("MixinChestBoatRendererArcaneSeal");
        }
        if (FMLLaunchHandler.side()
            .isClient() && loadedMods.contains("angelica")) {
            mixins.add("MixinAngelicaHandRenderer");
            mixins.add("MixinAngelicaWorldRenderingPipeline");
            mixins.add("MixinEntityHomingSparkDynamicLight");
            mixins.add("MixinEntitySpellDynamicLights");
        }
        if (FMLLaunchHandler.side()
            .isClient() && loadedMods.contains("TwilightForest")) {
            mixins.add("MixinTileEntityTFChestRendererArcaneSeal");
        }
        return mixins;
    }
}
