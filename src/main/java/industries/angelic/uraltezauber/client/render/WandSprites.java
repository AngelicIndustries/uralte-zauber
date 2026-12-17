package industries.angelic.uraltezauber.client.render;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

import javax.imageio.ImageIO;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.TextureStitchEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.common.wand.WandMaterial;
import industries.angelic.uraltezauber.common.wand.WandParts;

/** Rebuild from the active pack on every item atlas stitch. No per-frame texture uploads. */
@SideOnly(Side.CLIENT)
public final class WandSprites {

    public static final WandSprites INSTANCE = new WandSprites();
    private static final Map<WandParts, Sprite> WANDS = new HashMap<>();
    private static final Map<String, IIcon> ICONS = new HashMap<>();

    private static String key(WandMaterial material, SpellElement colour) {
        return material.id + "_" + (material.tier == null ? "magic" : colour.getSerializedName());
    }

    public static IIcon part(WandMaterial material, SpellElement colour) {
        return ICONS.get(key(material, colour));
    }

    public static IIcon wand(ItemStack stack, IIcon fallback) {
        WandParts recipe = WandParts.read(stack);
        Sprite sprite = recipe == null ? null : WANDS.get(recipe);
        return sprite == null ? fallback : sprite;
    }

    static String source(IIcon icon) {
        return icon instanceof Sprite sprite && sprite.original != null ? sprite.original : icon.getIconName();
    }

    @SubscribeEvent
    public void stitch(TextureStitchEvent.Pre event) {
        if (event.map.getTextureType() != 1) return;
        WANDS.clear();
        ICONS.clear();
        Map<String, BufferedImage> inputs = new HashMap<>();
        for (WandMaterial part : WandMaterial.values()) {
            if (part == WandMaterial.BLAZE) continue;
            for (SpellElement colour : SpellElement.values()) {
                if (part.tier == null && colour != SpellElement.MAGIC) continue;
                if (colour == SpellElement.MAGIC && (part == WandMaterial.SHARD || part == WandMaterial.CRYSTAL))
                    continue;
                String name = key(part, colour);
                if (part == WandMaterial.PRISMATIC) {
                    String original = colour == SpellElement.MAGIC ? "grand_crystal"
                        : "magic_crystal_" + colour.getSerializedName();
                    ICONS.put(name, event.map.registerIcon("uraltezauber:" + original));
                } else {
                    BufferedImage icon = WandPartArtwork
                        .icon(part, colour, path -> inputs.computeIfAbsent(path, WandSprites::read));
                    ICONS.put(name, new Sprite(event.map, name, icon, null));
                }
            }
        }

        WandArtwork art = new WandArtwork(WandSprites::read);
        for (WandMaterial tip : WandMaterial.values()) {
            if (tip.tier == null) continue;
            for (SpellElement colour : SpellElement.values()) {
                String original = "uraltezauber:" + WandArtwork.source(tip.tier, colour);
                for (WandMaterial rod : WandMaterial.values()) {
                    if (rod.slot != 1) continue;
                    for (WandMaterial end : WandMaterial.values()) {
                        if (end.slot != 0) continue;
                        WandParts parts = new WandParts(colour, tip, rod, end);
                        String name = key(tip, colour) + "_" + rod.id + "_" + end.id;
                        WANDS.put(parts, new Sprite(event.map, name, art.wand(parts), original));
                    }
                }
            }
        }
    }

    private static BufferedImage read(String path) {
        ResourceLocation location = path.equals("minecraft:blaze_rod")
            ? new ResourceLocation("minecraft", "textures/items/blaze_rod.png")
            : new ResourceLocation("uraltezauber", "textures/items/" + path + ".png");
        try (InputStream stream = Minecraft.getMinecraft()
            .getResourceManager()
            .getResource(location)
            .getInputStream()) {
            BufferedImage image = ImageIO.read(stream);
            if (image != null && image.getWidth() == image.getHeight()) return image;
        } catch (IOException e) {
            UralteZauber.LOG.warn("Could not read wand sprite {}", path, e);
        }
        return new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
    }

    private static final class Sprite extends TextureAtlasSprite {

        private BufferedImage pixels;
        private final String original;

        Sprite(TextureMap map, String name, BufferedImage pixels, String original) {
            super("uraltezauber:assembled/" + name);
            this.pixels = pixels;
            this.original = original;
            map.setTextureEntry(getIconName(), this);
        }

        @Override
        public boolean hasCustomLoader(IResourceManager manager, ResourceLocation location) {
            return true;
        }

        @Override
        public boolean load(IResourceManager manager, ResourceLocation location) {
            loadSprite(new BufferedImage[] { pixels }, null, false);
            pixels = null;
            return false;
        }
    }
}
