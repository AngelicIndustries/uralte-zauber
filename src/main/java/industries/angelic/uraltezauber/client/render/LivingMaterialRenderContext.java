package industries.angelic.uraltezauber.client.render;

import java.util.ArrayDeque;
import java.util.Deque;

import net.minecraft.util.ResourceLocation;

import com.github.bsideup.jabel.Desugar;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Restricts a base-skin texture substitution to one virtual living-model render call. Every texture bound during the
 * call goes through {@link #substitute}, whether the renderer binds it or the model does, as GeckoLib models do.
 */
@SideOnly(Side.CLIENT)
public final class LivingMaterialRenderContext {

    private static final ThreadLocal<Deque<Substitution>> TEXTURES = new ThreadLocal<>();
    /** Lets a substitution bind its source textures without substituting them in turn. */
    private static final Substitution NONE = new Substitution(null, null, false, 0, 0);
    /** Textures a whole statue's render call binds that are not its body: labels, glints, held items, icons. */
    private static final String[] NOT_SKINS = { "textures/font/", "textures/misc/", "textures/particle/",
        "textures/atlas/", "textures/gui/", "textures/map/" };

    /** Binds {@code texture} in place of every texture, in the model's UVs, as a dissolve or overlay does. */
    public static void push(ResourceLocation texture) {
        push(new Substitution(texture, null, false, 0, 0));
    }

    /** Turns every skin to {@code pattern}, keeping its alpha; see {@link SkinTextureCache#material}. */
    public static void pushMaterial(ResourceLocation pattern, boolean frost, int modelTextureWidth, int tint) {
        push(new Substitution(null, pattern, frost, modelTextureWidth, tint));
    }

    public static void pushFrost() {
        push(new Substitution(null, null, true, 0, 0));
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
        if (textures == null || original == null || SkinTextureCache.isDerived(original)) {
            return original;
        }
        Substitution substitution = textures.peek();
        if (substitution == null || substitution == NONE) {
            return original;
        }
        textures.push(NONE);
        try {
            return substitution.apply(original);
        } finally {
            textures.pop();
        }
    }

    @Desugar
    private record Substitution(ResourceLocation texture, ResourceLocation pattern, boolean frost,
        int modelTextureWidth, int tint) {

        ResourceLocation apply(ResourceLocation original) {
            if (texture != null) return texture;
            if (pattern != null && !isSkin(original)) return original;
            ResourceLocation skin = pattern == null ? original
                : SkinTextureCache.material(original, pattern, modelTextureWidth, tint);
            return frost ? SkinTextureCache.frost(skin) : skin;
        }
    }

    static boolean isSkin(ResourceLocation texture) {
        String path = texture.getResourcePath();
        for (String prefix : NOT_SKINS) if (path.startsWith(prefix)) return false;
        return true;
    }

    private LivingMaterialRenderContext() {}
}
