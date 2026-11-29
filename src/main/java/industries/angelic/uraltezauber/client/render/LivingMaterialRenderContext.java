package industries.angelic.uraltezauber.client.render;

import java.util.ArrayDeque;
import java.util.Deque;

import net.minecraft.util.ResourceLocation;

import com.github.bsideup.jabel.Desugar;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Restricts a base-skin texture substitution to one virtual living-model render call. */
@SideOnly(Side.CLIENT)
public final class LivingMaterialRenderContext {

    private static final ThreadLocal<Deque<Substitution>> TEXTURES = new ThreadLocal<>();

    public static void push(ResourceLocation texture) {
        push(texture, false);
    }

    public static void push(ResourceLocation texture, boolean frost) {
        push(new Substitution(texture, frost));
    }

    public static void pushFrost() {
        push(new Substitution(null, true));
    }

    private static void push(Substitution substitution) {
        Deque<Substitution> textures = TEXTURES.get();
        if (textures == null) {
            textures = new ArrayDeque<>();
            TEXTURES.set(textures);
        }
        textures.push(substitution);
    }

    public static void pop() {
        Deque<Substitution> textures = TEXTURES.get();
        if (textures == null || textures.isEmpty()) {
            return;
        }
        textures.pop();
        if (textures.isEmpty()) {
            TEXTURES.remove();
        }
    }

    public static ResourceLocation substitute(ResourceLocation original) {
        Deque<Substitution> textures = TEXTURES.get();
        if (textures == null) {
            return original;
        }
        Substitution substitution = textures.peek();
        ResourceLocation source = substitution.texture == null ? original : substitution.texture;
        return substitution.frost ? FrostSkinTextureCache.resolve(source) : source;
    }

    /**
     * Substitutes a texture bound straight through the texture manager, as GeckoLib models do, so a material skin
     * covers them too. Frost is left to {@link #substitute}: it derives a texture from each source it is given.
     */
    public static ResourceLocation substituteDirect(ResourceLocation original) {
        Deque<Substitution> textures = TEXTURES.get();
        if (textures == null) {
            return original;
        }
        Substitution substitution = textures.peek();
        return substitution.texture == null || substitution.frost ? original : substitution.texture;
    }

    @Desugar
    private record Substitution(ResourceLocation texture, boolean frost) {}

    private LivingMaterialRenderContext() {}
}
