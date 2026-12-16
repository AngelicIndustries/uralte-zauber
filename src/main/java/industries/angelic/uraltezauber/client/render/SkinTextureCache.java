package industries.angelic.uraltezauber.client.render;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.HashMap;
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

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import com.github.bsideup.jabel.Desugar;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.mixins.early.MixinThreadDownloadImageDataAccessor;

/**
 * Bakes skins derived from a mob's own texture, in its own UV layout: the frost pattern blended over it, or a material
 * (ice, stone, wood...) that takes its place. Either keeps the skin's alpha, so cut-out wings, fins and membranes stay
 * the shape they were, and a skin of any size or model, GeckoLib's included, gets the pattern at its own pixel scale.
 */
@SideOnly(Side.CLIENT)
public final class SkinTextureCache implements IResourceManagerReloadListener {

    private static final SkinTextureCache INSTANCE = new SkinTextureCache();
    private static final ResourceLocation FROST_PATTERN = new ResourceLocation(
        UralteZauber.MODID,
        "textures/entity/frost_overlay.png");
    private static final String DYNAMIC_NAME = "uraltezauber_skin";
    private static final float FROST_STRENGTH = 0.7F;
    /** Texels of the model a material pattern spans, as the block textures they come from span a block. */
    static final int MATERIAL_TILE_TEXELS = 16;
    private static final int MAX_SOURCE_PIXELS = 4 * 1024 * 1024;
    private static final int MAX_CACHED_PIXELS = 16 * 1024 * 1024;
    private static final int MAX_CACHE_ENTRIES = 256;
    public static final int OPAQUE_WHITE = 0xFFFFFFFF;

    private final LinkedHashMap<Key, Entry> textures = new LinkedHashMap<>(16, 0.75F, true);
    private final Map<ResourceLocation, Pattern> patterns = new HashMap<>();
    private int cachedPixels;

    public static void init() {
        IResourceManager resources = Minecraft.getMinecraft()
            .getResourceManager();
        if (resources instanceof IReloadableResourceManager reloadable) {
            reloadable.registerReloadListener(INSTANCE);
        }
    }

    /** The skin with the frost pattern blended over it. */
    public static ResourceLocation frost(ResourceLocation source) {
        return source == null ? null : INSTANCE.resolve(new Key(source, null, 0, OPAQUE_WHITE));
    }

    /**
     * The skin turned to a material: the pattern's colours under the skin's alpha.
     *
     * @param modelTextureWidth the texture width the model's UVs assume, or 0 when unknown; with it a high-resolution
     *                          skin gets the pattern at the model's scale rather than its own pixels'
     * @param tint              an ARGB colour the material is multiplied by, its alpha included: baked in, because
     *                          renderers such as GeckoLib's give every vertex a colour of their own
     */
    public static ResourceLocation material(ResourceLocation source, ResourceLocation pattern, int modelTextureWidth,
        int tint) {
        return source == null || pattern == null ? source
            : INSTANCE.resolve(new Key(source, pattern, Math.max(0, modelTextureWidth), tint));
    }

    /** True for a texture this cache made, which is never derived from again. */
    public static boolean isDerived(ResourceLocation location) {
        return location != null && "minecraft".equals(location.getResourceDomain())
            && location.getResourcePath()
                .startsWith("dynamic/" + DYNAMIC_NAME + "_");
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
        patterns.clear();
        cachedPixels = 0;
    }

    private synchronized ResourceLocation resolve(Key key) {
        Minecraft minecraft = Minecraft.getMinecraft();
        TextureManager textureManager = minecraft.getTextureManager();
        ITextureObject sourceTexture = textureManager.getTexture(key.source);
        Object sourceRevision = revisionOf(sourceTexture);
        Entry cached = textures.get(key);
        if (cached != null && cached.matches(sourceTexture, sourceRevision)) {
            return cached.location;
        }

        textureManager.bindTexture(key.source);
        sourceTexture = textureManager.getTexture(key.source);
        sourceRevision = revisionOf(sourceTexture);
        if (cached != null && cached.matches(sourceTexture, sourceRevision)) {
            return cached.location;
        }
        remove(key, cached, textureManager);

        Entry generated = generate(minecraft, textureManager, key, sourceTexture, sourceRevision);
        textures.put(key, generated);
        cachedPixels += generated.pixelCount;
        trim(textureManager);
        return generated.location;
    }

    /** Reads the bound source texture back from the GPU, so downloaded and dynamic skins work as well as files. */
    private Entry generate(Minecraft minecraft, TextureManager textureManager, Key key, ITextureObject sourceTexture,
        Object sourceRevision) {
        Pattern pattern = sourceTexture == null ? null
            : pattern(minecraft.getResourceManager(), key.pattern == null ? FROST_PATTERN : key.pattern);
        if (pattern == null) {
            return Entry.fallback(key.source, sourceTexture, sourceRevision);
        }
        try {
            int width = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH);
            int height = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
            long pixelCount = (long) width * height;
            if (width <= 0 || height <= 0 || pixelCount > MAX_SOURCE_PIXELS) {
                UralteZauber.debug("Not deriving a skin from {}: its texture is {}x{}", key.source, width, height);
                return Entry.fallback(key.source, sourceTexture, sourceRevision);
            }

            ByteBuffer sourcePixels = BufferUtils.createByteBuffer((int) pixelCount * 4);
            GL11.glGetTexImage(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, sourcePixels);
            DynamicTexture derived = new DynamicTexture(width, height);
            int[] pixels = derived.getTextureData();
            int tile = tilePixels(width, key.modelTextureWidth);
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int pixel = y * width + x;
                    int byteOffset = pixel * 4;
                    int source = sourcePixels.get(byteOffset + 3) << 24 | (sourcePixels.get(byteOffset) & 0xFF) << 16
                        | (sourcePixels.get(byteOffset + 1) & 0xFF) << 8
                        | sourcePixels.get(byteOffset + 2) & 0xFF;
                    pixels[pixel] = key.pattern == null
                        ? blend(
                            source,
                            pattern.pixels[y % pattern.height * pattern.width + x % pattern.width],
                            FROST_STRENGTH)
                        : replace(source, pattern.sample(x, y, tile), key.tint);
                }
            }
            derived.updateDynamicTexture();
            ResourceLocation location = textureManager.getDynamicTextureLocation(DYNAMIC_NAME, derived);
            UralteZauber.debug(
                "Derived {} skin {} from {} ({}x{})",
                key.pattern == null ? "frost" : key.pattern,
                location,
                key.source,
                width,
                height);
            return Entry.generated(sourceTexture, sourceRevision, location, (int) pixelCount);
        } catch (RuntimeException | LinkageError exception) {
            UralteZauber.debug("Could not derive a skin from {}: {}", key.source, exception.toString());
            return Entry.fallback(key.source, sourceTexture, sourceRevision);
        }
    }

    /** How many skin pixels one repeat of a material pattern covers. */
    static int tilePixels(int skinWidth, int modelTextureWidth) {
        if (modelTextureWidth <= 0 || skinWidth <= 0) return MATERIAL_TILE_TEXELS;
        return Math.max(1, Math.round((float) MATERIAL_TILE_TEXELS * skinWidth / modelTextureWidth));
    }

    private Pattern pattern(IResourceManager resourceManager, ResourceLocation location) {
        Pattern cached = patterns.get(location);
        if (cached != null) {
            return cached.pixels == null ? null : cached;
        }
        Pattern loaded = Pattern.MISSING;
        try (InputStream input = resourceManager.getResource(location)
            .getInputStream()) {
            BufferedImage image = ImageIO.read(input);
            if (image != null && image.getWidth() > 0 && image.getHeight() > 0) {
                int width = image.getWidth();
                // An animated block texture is a strip of square frames: take the first.
                int height = Math.min(image.getHeight(), width);
                loaded = new Pattern(image.getRGB(0, 0, width, height, null, 0, width), width, height);
            }
        } catch (IOException | RuntimeException exception) {
            UralteZauber.debug("Could not load skin pattern {}: {}", location, exception.toString());
        }
        patterns.put(location, loaded);
        return loaded.pixels == null ? null : loaded;
    }

    private void remove(Key key, Entry entry, TextureManager textureManager) {
        if (entry == null) {
            return;
        }
        textures.remove(key);
        cachedPixels -= entry.pixelCount;
        entry.delete(textureManager);
    }

    private void trim(TextureManager textureManager) {
        Iterator<Map.Entry<Key, Entry>> iterator = textures.entrySet()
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

    /** The material's colour times the tint, masked by its own alpha, the skin's and the tint's. */
    static int replace(int source, int material, int tint) {
        int alpha = ((source >>> 24) * (material >>> 24) * (tint >>> 24) + 32512) / 65025;
        if (alpha == 0) return 0;
        return alpha << 24 | multiply(material >>> 16, tint >>> 16) << 16
            | multiply(material >>> 8, tint >>> 8) << 8
            | multiply(material, tint);
    }

    private static int multiply(int channel, int tint) {
        return ((channel & 0xFF) * (tint & 0xFF) + 127) / 255;
    }

    private static int blendChannel(int source, int frost, int frostAlpha, int inverse) {
        return (frost * frostAlpha + source * inverse + 127) / 255;
    }

    @Desugar
    private record Key(ResourceLocation source, ResourceLocation pattern, int modelTextureWidth, int tint) {}

    @Desugar
    record Pattern(int[] pixels, int width, int height) {

        static final Pattern MISSING = new Pattern(null, 0, 0);

        /** The pattern pixel at a skin pixel, one repeat spanning {@code tile} skin pixels each way. */
        int sample(int x, int y, int tile) {
            int u = Math.floorMod(x, tile) * width / tile;
            int v = Math.floorMod(y, tile) * height / tile;
            return pixels[v * width + u];
        }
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

    private SkinTextureCache() {}
}
