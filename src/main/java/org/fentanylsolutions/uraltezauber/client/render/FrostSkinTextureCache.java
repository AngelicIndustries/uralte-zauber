package org.fentanylsolutions.uraltezauber.client.render;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.imageio.ImageIO;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourceManagerReloadListener;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.mixins.early.MixinThreadDownloadImageDataAccessor;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Caches a single-pass skin with the repeating frost pattern baked into its pixels. */
@SideOnly(Side.CLIENT)
public final class FrostSkinTextureCache implements IResourceManagerReloadListener {

    private static final FrostSkinTextureCache INSTANCE = new FrostSkinTextureCache();
    private static final ResourceLocation FROST_PATTERN = new ResourceLocation(
        UralteZauber.MODID,
        "textures/entity/frost_overlay.png");
    private static final float FROST_STRENGTH = 0.7F;
    private static final int MAX_SOURCE_PIXELS = 4 * 1024 * 1024;
    private static final int MAX_CACHED_PIXELS = 8 * 1024 * 1024;
    private static final int MAX_CACHE_ENTRIES = 256;

    private final LinkedHashMap<ResourceLocation, Entry> textures = new LinkedHashMap<>(16, 0.75F, true);
    private int[] frostPixels;
    private int frostWidth;
    private int frostHeight;
    private int cachedPixels;

    public static void init() {
        IResourceManager resources = Minecraft.getMinecraft()
            .getResourceManager();
        if (resources instanceof IReloadableResourceManager reloadable) {
            reloadable.registerReloadListener(INSTANCE);
        }
    }

    public static ResourceLocation resolve(ResourceLocation source) {
        return source == null ? null : INSTANCE.resolveTexture(source);
    }

    @Override
    public synchronized void onResourceManagerReload(IResourceManager resourceManager) {
        TextureManager textureManager = Minecraft.getMinecraft()
            .getTextureManager();
        if (textureManager != null) {
            for (Entry entry : textures.values()) {
                entry.delete(textureManager);
            }
        }
        textures.clear();
        cachedPixels = 0;
        frostPixels = null;
        frostWidth = 0;
        frostHeight = 0;
    }

    private synchronized ResourceLocation resolveTexture(ResourceLocation sourceLocation) {
        Minecraft minecraft = Minecraft.getMinecraft();
        TextureManager textureManager = minecraft.getTextureManager();
        ITextureObject sourceTexture = textureManager.getTexture(sourceLocation);
        Object sourceRevision = revisionOf(sourceTexture);
        Entry cached = textures.get(sourceLocation);
        if (cached != null && cached.matches(sourceTexture, sourceRevision)) {
            return cached.location;
        }

        textureManager.bindTexture(sourceLocation);
        sourceTexture = textureManager.getTexture(sourceLocation);
        sourceRevision = revisionOf(sourceTexture);
        if (cached != null && cached.matches(sourceTexture, sourceRevision)) {
            return cached.location;
        }
        remove(sourceLocation, cached, textureManager);

        Entry generated = generate(minecraft, textureManager, sourceLocation, sourceTexture, sourceRevision);
        textures.put(sourceLocation, generated);
        cachedPixels += generated.pixelCount;
        trim(textureManager);
        return generated.location;
    }

    private Entry generate(Minecraft minecraft, TextureManager textureManager, ResourceLocation sourceLocation,
        ITextureObject sourceTexture, Object sourceRevision) {
        if (sourceTexture == null || !loadFrostPattern(minecraft.getResourceManager())) {
            return Entry.fallback(sourceLocation, sourceTexture, sourceRevision);
        }
        try {
            int width = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH);
            int height = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
            long pixelCount = (long) width * height;
            if (width <= 0 || height <= 0 || pixelCount > MAX_SOURCE_PIXELS) {
                UralteZauber.debug(
                    "Skipping frosted skin cache for {} because its texture is {}x{}",
                    sourceLocation,
                    width,
                    height);
                return Entry.fallback(sourceLocation, sourceTexture, sourceRevision);
            }

            ByteBuffer sourcePixels = BufferUtils.createByteBuffer((int) pixelCount * 4);
            GL11.glGetTexImage(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, sourcePixels);
            DynamicTexture fusedTexture = new DynamicTexture(width, height);
            int[] fusedPixels = fusedTexture.getTextureData();
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int pixel = y * width + x;
                    int byteOffset = pixel * 4;
                    int source = sourcePixels.get(byteOffset + 3) << 24 | (sourcePixels.get(byteOffset) & 0xFF) << 16
                        | (sourcePixels.get(byteOffset + 1) & 0xFF) << 8
                        | sourcePixels.get(byteOffset + 2) & 0xFF;
                    int frost = frostPixels[y % frostHeight * frostWidth + x % frostWidth];
                    fusedPixels[pixel] = blend(source, frost, FROST_STRENGTH);
                }
            }
            fusedTexture.updateDynamicTexture();
            ResourceLocation fusedLocation = textureManager
                .getDynamicTextureLocation("uraltezauber_frost_skin", fusedTexture);
            UralteZauber.debug(
                "Cached single-pass frosted skin {} as {} ({}x{})",
                sourceLocation,
                fusedLocation,
                width,
                height);
            return Entry.generated(sourceTexture, sourceRevision, fusedLocation, (int) pixelCount);
        } catch (RuntimeException | LinkageError exception) {
            UralteZauber.debug("Could not build cached frosted skin for {}: {}", sourceLocation, exception.toString());
            return Entry.fallback(sourceLocation, sourceTexture, sourceRevision);
        }
    }

    private boolean loadFrostPattern(IResourceManager resourceManager) {
        if (frostPixels != null) {
            return true;
        }
        try (InputStream input = resourceManager.getResource(FROST_PATTERN)
            .getInputStream()) {
            BufferedImage image = ImageIO.read(input);
            if (image == null || image.getWidth() <= 0 || image.getHeight() <= 0) {
                return false;
            }
            frostWidth = image.getWidth();
            frostHeight = image.getHeight();
            frostPixels = image.getRGB(0, 0, frostWidth, frostHeight, null, 0, frostWidth);
            return true;
        } catch (IOException | RuntimeException exception) {
            UralteZauber.debug("Could not load frost skin pattern: {}", exception.toString());
            return false;
        }
    }

    private void remove(ResourceLocation source, Entry entry, TextureManager textureManager) {
        if (entry == null) {
            return;
        }
        textures.remove(source);
        cachedPixels -= entry.pixelCount;
        entry.delete(textureManager);
    }

    private void trim(TextureManager textureManager) {
        Iterator<Map.Entry<ResourceLocation, Entry>> iterator = textures.entrySet()
            .iterator();
        while ((textures.size() > MAX_CACHE_ENTRIES || cachedPixels > MAX_CACHED_PIXELS) && iterator.hasNext()) {
            Entry entry = iterator.next()
                .getValue();
            iterator.remove();
            cachedPixels -= entry.pixelCount;
            entry.delete(textureManager);
        }
    }

    private static Object revisionOf(ITextureObject texture) {
        return texture instanceof MixinThreadDownloadImageDataAccessor downloaded ? downloaded.uraltezauber$getImage()
            : null;
    }

    static int blend(int source, int frost, float strength) {
        int sourceAlpha = source >>> 24;
        int frostAlpha = Math.round((frost >>> 24) * Math.max(0, Math.min(1, strength)));
        if (sourceAlpha == 0 || frostAlpha == 0) {
            return source;
        }
        int inverse = 255 - frostAlpha;
        int red = blendChannel(source >>> 16 & 0xFF, frost >>> 16 & 0xFF, frostAlpha, inverse);
        int green = blendChannel(source >>> 8 & 0xFF, frost >>> 8 & 0xFF, frostAlpha, inverse);
        int blue = blendChannel(source & 0xFF, frost & 0xFF, frostAlpha, inverse);
        return sourceAlpha << 24 | red << 16 | green << 8 | blue;
    }

    private static int blendChannel(int source, int frost, int frostAlpha, int inverse) {
        return (frost * frostAlpha + source * inverse + 127) / 255;
    }

    private static final class Entry {

        private final ITextureObject sourceTexture;
        private final Object sourceRevision;
        private final ResourceLocation location;
        private final int pixelCount;
        private final boolean generated;

        private Entry(ITextureObject sourceTexture, Object sourceRevision, ResourceLocation location, int pixelCount,
            boolean generated) {
            this.sourceTexture = sourceTexture;
            this.sourceRevision = sourceRevision;
            this.location = location;
            this.pixelCount = pixelCount;
            this.generated = generated;
        }

        private static Entry generated(ITextureObject sourceTexture, Object sourceRevision, ResourceLocation location,
            int pixelCount) {
            return new Entry(sourceTexture, sourceRevision, location, pixelCount, true);
        }

        private static Entry fallback(ResourceLocation source, ITextureObject sourceTexture, Object sourceRevision) {
            return new Entry(sourceTexture, sourceRevision, source, 0, false);
        }

        private boolean matches(ITextureObject currentTexture, Object currentRevision) {
            return sourceTexture == currentTexture && sourceRevision == currentRevision;
        }

        private void delete(TextureManager textureManager) {
            if (generated) {
                textureManager.deleteTexture(location);
            }
        }
    }

    private FrostSkinTextureCache() {}
}
