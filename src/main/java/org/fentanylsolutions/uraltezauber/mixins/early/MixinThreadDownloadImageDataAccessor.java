package org.fentanylsolutions.uraltezauber.mixins.early;

import java.awt.image.BufferedImage;

import net.minecraft.client.renderer.ThreadDownloadImageData;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Exposes downloaded-skin revisions so a cached frosted skin is rebuilt exactly once when the download lands. */
@Mixin(ThreadDownloadImageData.class)
public interface MixinThreadDownloadImageDataAccessor {

    @Accessor("bufferedImage")
    BufferedImage uraltezauber$getImage();
}
