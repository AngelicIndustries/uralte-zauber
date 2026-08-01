package org.fentanylsolutions.uraltezauber.common.compat.etfuturum;

import net.minecraft.util.ResourceLocation;

/** Resource names supplied by the pinned GTNH Et Futurum Requiem build. */
public final class EtFuturumAssets {

    public static final ResourceLocation HUSK_TEXTURE = new ResourceLocation("textures/entity/zombie/husk.png");
    public static final ResourceLocation STRAY_TEXTURE = new ResourceLocation("textures/entity/skeleton/stray.png");
    public static final ResourceLocation STRAY_OVERLAY = new ResourceLocation(
        "textures/entity/skeleton/stray_overlay.png");

    private static final String SOUND_NAMESPACE = "minecraft_1.21.10:";

    public static String sound(String path) {
        return SOUND_NAMESPACE + path;
    }

    private EtFuturumAssets() {}
}
