package org.fentanylsolutions.uraltezauber.client.render;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import javax.imageio.ImageIO;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourceManagerReloadListener;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Converts artist-authored black crystal masks into cached tintable white-alpha textures. */
@SideOnly(Side.CLIENT)
public final class WandCrystalMaskTexture implements IResourceManagerReloadListener {

    private static final WandCrystalMaskTexture INSTANCE = new WandCrystalMaskTexture();
    private static final ResourceLocation FALLBACK = new ResourceLocation(
        UralteZauber.MODID,
        "textures/items/wand_novice_crystal_mask.png");

    private final Map<ResourceLocation, Mask> masks = new HashMap<>();
    private final Set<ResourceLocation> missingMasks = new HashSet<>();

    public static void init() {
        IResourceManager resources = Minecraft.getMinecraft()
            .getResourceManager();
        if (resources instanceof IReloadableResourceManager reloadable) {
            reloadable.registerReloadListener(INSTANCE);
        }
    }

    static Mask bind(ResourceLocation requestedSource) {
        return INSTANCE.bindTexture(requestedSource);
    }

    @Override
    public void onResourceManagerReload(IResourceManager resourceManager) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.getTextureManager() != null) {
            for (Mask mask : masks.values()) {
                minecraft.getTextureManager()
                    .deleteTexture(mask.texture);
            }
        }
        masks.clear();
        missingMasks.clear();
    }

    private Mask bindTexture(ResourceLocation requestedSource) {
        Minecraft minecraft = Minecraft.getMinecraft();
        ResourceLocation source = requestedSource == null ? FALLBACK : requestedSource;
        Mask mask = load(minecraft, source, false);
        if (mask == null && !FALLBACK.equals(source)) {
            mask = load(minecraft, FALLBACK, true);
        }
        if (mask == null) {
            return null;
        }
        minecraft.getTextureManager()
            .bindTexture(mask.texture);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        return mask;
    }

    private Mask load(Minecraft minecraft, ResourceLocation sourceLocation, boolean required) {
        Mask cached = masks.get(sourceLocation);
        if (cached != null) {
            return cached;
        }
        if (missingMasks.contains(sourceLocation)) {
            return null;
        }

        try (InputStream input = minecraft.getResourceManager()
            .getResource(sourceLocation)
            .getInputStream()) {
            BufferedImage source = ImageIO.read(input);
            if (source == null || source.getWidth() <= 0 || source.getHeight() <= 0) {
                missingMasks.add(sourceLocation);
                if (required) {
                    UralteZauber.LOG.warn("Fallback crystal mask {} is not a readable image", sourceLocation);
                }
                return null;
            }
            BufferedImage tintable = new BufferedImage(
                source.getWidth(),
                source.getHeight(),
                BufferedImage.TYPE_INT_ARGB);
            boolean[] opaquePixels = new boolean[source.getWidth() * source.getHeight()];
            for (int y = 0; y < source.getHeight(); y++) {
                for (int x = 0; x < source.getWidth(); x++) {
                    int alpha = source.getRGB(x, y) >>> 24;
                    opaquePixels[y * source.getWidth() + x] = alpha != 0;
                    tintable.setRGB(x, y, alpha == 0 ? 0 : alpha << 24 | 0xFFFFFF);
                }
            }

            ResourceLocation textureLocation = dynamicLocation(sourceLocation);
            if (!minecraft.getTextureManager()
                .loadTexture(textureLocation, new DynamicTexture(tintable))) {
                missingMasks.add(sourceLocation);
                return null;
            }
            Mask mask = new Mask(textureLocation, source.getWidth(), source.getHeight(), opaquePixels);
            masks.put(sourceLocation, mask);
            return mask;
        } catch (IOException | RuntimeException exception) {
            missingMasks.add(sourceLocation);
            if (required) {
                UralteZauber.LOG.warn("Could not prepare fallback wand crystal mask {}", sourceLocation, exception);
            }
            return null;
        }
    }

    private static ResourceLocation dynamicLocation(ResourceLocation source) {
        String path = source.getResourceDomain() + "_" + source.getResourcePath();
        path = path.replace('/', '_')
            .replace('.', '_');
        return new ResourceLocation(UralteZauber.MODID, "dynamic/wand_crystal_masks/" + path);
    }

    static final class Mask {

        private final ResourceLocation texture;
        private final int width;
        private final int height;
        private final boolean[] opaquePixels;

        private Mask(ResourceLocation texture, int width, int height, boolean[] opaquePixels) {
            this.texture = texture;
            this.width = width;
            this.height = height;
            this.opaquePixels = opaquePixels;
        }

        int width() {
            return width;
        }

        int height() {
            return height;
        }

        boolean isOpaque(int x, int y) {
            return x >= 0 && y >= 0 && x < width && y < height && opaquePixels[y * width + x];
        }
    }

    private WandCrystalMaskTexture() {}
}
