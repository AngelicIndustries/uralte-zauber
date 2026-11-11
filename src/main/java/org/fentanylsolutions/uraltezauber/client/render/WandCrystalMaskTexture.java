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
    /** Each wand's own crystal: its texels where its mask covers it, keyed by the wand's texture. */
    private final Map<ResourceLocation, Mask> colours = new HashMap<>();
    private final Set<ResourceLocation> missingColours = new HashSet<>();
    /** A soft blurred bloom of each wand's crystal colours, for the halo around it. */
    private final Map<ResourceLocation, Halo> halos = new HashMap<>();
    /** How far a halo reaches past its crystal, in texels, and how finely it is drawn. */
    private static final int HALO_MARGIN = 6, HALO_SCALE = 4;
    private static final double HALO_SIGMA = 2.2 * HALO_SCALE;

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

    /**
     * Binds the wand's own crystal, in its own colours, for the crystal of the wand texture {@code wandSource}, as
     * {@code maskSource} (or the fallback) outlines it. Returns {@code null} when either cannot be read.
     */
    static Mask bindColours(ResourceLocation wandSource, ResourceLocation maskSource) {
        return INSTANCE.bindColourTexture(wandSource, maskSource);
    }

    /** Binds the halo of the wand's crystal: a soft bloom of its colours, larger than the crystal. */
    static Halo bindHalo(ResourceLocation wandSource, ResourceLocation maskSource) {
        return INSTANCE.bindHaloTexture(wandSource, maskSource);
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
        if (minecraft.getTextureManager() != null) for (Mask crystal : colours.values()) minecraft.getTextureManager()
            .deleteTexture(crystal.texture);
        colours.clear();
        missingColours.clear();
        if (minecraft.getTextureManager() != null) for (Halo halo : halos.values()) minecraft.getTextureManager()
            .deleteTexture(halo.texture);
        halos.clear();
    }

    private Halo bindHaloTexture(ResourceLocation wandSource, ResourceLocation maskSource) {
        Halo halo = halos.get(wandSource);
        if (halo == null) {
            Mask crystal = bindColourTexture(wandSource, maskSource);
            if (crystal == null) return null;
            halo = buildHalo(wandSource, crystal);
            if (halo == null) return null;
            halos.put(wandSource, halo);
        }
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(halo.texture);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        return halo;
    }

    /**
     * Blurs the crystal's colours, made more vivid, into a canvas reaching {@link #HALO_MARGIN} texels past it: each
     * pixel keeps the hue of the crystal near it, and fades with distance from it.
     */
    private Halo buildHalo(ResourceLocation wandSource, Mask crystal) {
        Minecraft minecraft = Minecraft.getMinecraft();
        BufferedImage wand;
        try (InputStream input = minecraft.getResourceManager()
            .getResource(wandSource)
            .getInputStream()) {
            wand = ImageIO.read(input);
        } catch (IOException | RuntimeException exception) {
            return null;
        }
        if (wand == null) return null;
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, maxX = -1, maxY = -1;
        for (int y = 0; y < crystal.height(); y++)
            for (int x = 0; x < crystal.width(); x++) if (crystal.isOpaque(x, y)) {
                minX = Math.min(minX, x);
                minY = Math.min(minY, y);
                maxX = Math.max(maxX, x);
                maxY = Math.max(maxY, y);
            }
        if (maxX < 0) return null;
        int left = minX - HALO_MARGIN, top = minY - HALO_MARGIN;
        int texelsWide = maxX - minX + 1 + 2 * HALO_MARGIN, texelsHigh = maxY - minY + 1 + 2 * HALO_MARGIN;
        int width = texelsWide * HALO_SCALE, height = texelsHigh * HALO_SCALE;
        float[] red = new float[width * height], green = new float[width * height], blue = new float[width * height],
            cover = new float[width * height];
        for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) {
            int tx = left + x / HALO_SCALE, ty = top + y / HALO_SCALE;
            if (!crystal.isOpaque(tx, ty)) continue;
            float[] hsb = java.awt.Color.RGBtoHSB(
                wand.getRGB(tx, ty) >> 16 & 255,
                wand.getRGB(tx, ty) >> 8 & 255,
                wand.getRGB(tx, ty) & 255,
                null);
            int vivid = java.awt.Color.HSBtoRGB(hsb[0], Math.min(1, hsb[1] * 1.6F + 0.15F), 1);
            int i = y * width + x;
            red[i] = (vivid >> 16 & 255) / 255F;
            green[i] = (vivid >> 8 & 255) / 255F;
            blue[i] = (vivid & 255) / 255F;
            cover[i] = 1;
        }
        float[] kernel = gaussian(HALO_SIGMA);
        for (float[] channel : new float[][] { red, green, blue, cover }) blur(channel, width, height, kernel);
        float peak = 0;
        for (float c : cover) peak = Math.max(peak, c);
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) {
            int i = y * width + x;
            float c = cover[i];
            if (c <= 1.0E-4F) continue;
            int alpha = Math.round(Math.min(1, c / peak) * 255);
            image.setRGB(
                x,
                y,
                alpha << 24 | channel(red[i] / c) << 16 | channel(green[i] / c) << 8 | channel(blue[i] / c));
        }
        ResourceLocation textureLocation = new ResourceLocation(
            UralteZauber.MODID,
            "dynamic/wand_crystal_halos/"
                + (wandSource.getResourceDomain() + "_" + wandSource.getResourcePath()).replace('/', '_')
                    .replace('.', '_'));
        if (!minecraft.getTextureManager()
            .loadTexture(textureLocation, new DynamicTexture(image))) return null;
        // In the item's own space the icon is mirrored: x = 1 - u, y = 1 - v
        float size = crystal.width();
        return new Halo(
            textureLocation,
            1 - (left + texelsWide) / size,
            1 - (top + texelsHigh) / size,
            1 - left / size,
            1 - top / size);
    }

    private static int channel(float value) {
        return Math.max(0, Math.min(255, Math.round(value * 255)));
    }

    private static float[] gaussian(double sigma) {
        int radius = (int) Math.ceil(sigma * 3);
        float[] kernel = new float[radius * 2 + 1];
        float sum = 0;
        for (int i = -radius; i <= radius; i++)
            sum += kernel[i + radius] = (float) Math.exp(-i * i / (2 * sigma * sigma));
        for (int i = 0; i < kernel.length; i++) kernel[i] /= sum;
        return kernel;
    }

    private static void blur(float[] channel, int width, int height, float[] kernel) {
        int radius = kernel.length / 2;
        float[] across = new float[channel.length];
        for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) {
            float sum = 0;
            for (int k = -radius; k <= radius; k++) {
                int sx = x + k;
                if (sx >= 0 && sx < width) sum += channel[y * width + sx] * kernel[k + radius];
            }
            across[y * width + x] = sum;
        }
        for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) {
            float sum = 0;
            for (int k = -radius; k <= radius; k++) {
                int sy = y + k;
                if (sy >= 0 && sy < height) sum += across[sy * width + x] * kernel[k + radius];
            }
            channel[y * width + x] = sum;
        }
    }

    /** A crystal's halo texture, and the square of the item's own space it covers. */
    static final class Halo {

        private final ResourceLocation texture;
        final float minX, minY, maxX, maxY;

        private Halo(ResourceLocation texture, float minX, float minY, float maxX, float maxY) {
            this.texture = texture;
            this.minX = minX;
            this.minY = minY;
            this.maxX = maxX;
            this.maxY = maxY;
        }
    }

    private Mask bindColourTexture(ResourceLocation wandSource, ResourceLocation maskSource) {
        Mask mask = bindTexture(maskSource);
        if (mask == null || wandSource == null) return null;
        Mask crystal = colours.get(wandSource);
        if (crystal == null && !missingColours.contains(wandSource)) crystal = loadColours(wandSource, mask);
        if (crystal == null) return null;
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(crystal.texture);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        return crystal;
    }

    private Mask loadColours(ResourceLocation wandSource, Mask mask) {
        Minecraft minecraft = Minecraft.getMinecraft();
        try (InputStream input = minecraft.getResourceManager()
            .getResource(wandSource)
            .getInputStream()) {
            BufferedImage wand = ImageIO.read(input);
            if (wand == null || wand.getWidth() <= 0 || wand.getHeight() <= 0) {
                missingColours.add(wandSource);
                return null;
            }
            int width = wand.getWidth(), height = wand.getHeight();
            BufferedImage crystal = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            boolean[] opaque = new boolean[width * height];
            for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) {
                // The mask may be drawn at another size than the wand
                boolean covered = mask.isOpaque(x * mask.width() / width, y * mask.height() / height);
                int argb = wand.getRGB(x, y);
                boolean inside = covered && argb >>> 24 != 0;
                opaque[y * width + x] = inside;
                crystal.setRGB(x, y, inside ? argb | 0xFF000000 : 0);
            }
            ResourceLocation textureLocation = new ResourceLocation(
                UralteZauber.MODID,
                "dynamic/wand_crystal_colours/"
                    + (wandSource.getResourceDomain() + "_" + wandSource.getResourcePath()).replace('/', '_')
                        .replace('.', '_'));
            if (!minecraft.getTextureManager()
                .loadTexture(textureLocation, new DynamicTexture(crystal))) {
                missingColours.add(wandSource);
                return null;
            }
            Mask colour = new Mask(textureLocation, width, height, opaque);
            colours.put(wandSource, colour);
            return colour;
        } catch (IOException | RuntimeException exception) {
            missingColours.add(wandSource);
            return null;
        }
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
