package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.util.IIcon;

import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;

import com.github.bsideup.jabel.Desugar;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Tiny element-specific motes emitted by a ready wand crystal. */
@SideOnly(Side.CLIENT)
public final class ReadySpellParticles {

    public static Palette palette(SpellElement element) {
        return switch (element) {
            case MAGIC -> new Palette(0.62F, 0.32F, 1, 0.95F, 0.65F, 1);
            case FIRE -> new Palette(1, 0.18F, 0.03F, 1, 0.72F, 0.12F);
            case ICE -> new Palette(0.25F, 0.72F, 1, 0.85F, 0.96F, 1);
            case LIGHTNING -> new Palette(0.08F, 0.68F, 1, 0.7F, 0.96F, 1);
            case NECROMANCY -> new Palette(0.38F, 0.04F, 0.55F, 0.9F, 0.18F, 1);
            case EARTH -> new Palette(0.12F, 0.72F, 0.06F, 0.62F, 1, 0.2F);
            case SORCERY -> new Palette(0.2F, 0.92F, 0.62F, 0.55F, 1, 0.9F);
            case HEALING -> new Palette(1, 0.72F, 0.08F, 1, 1, 0.45F);
        };
    }

    public static int sparkleFrameCount() {
        return MagicMissileEffects.sparkleIcons().length;
    }

    public static IIcon sparkleIcon(int frame) {
        return MagicMissileEffects.sparkleIcons()[Math.floorMod(frame, sparkleFrameCount())];
    }

    public static int leafVariantCount() {
        return SnareEffects.leafIcons().length;
    }

    public static IIcon leafIcon(int variant) {
        return SnareEffects.leafIcons()[Math.floorMod(variant, leafVariantCount())];
    }

    public static int flameVariantCount() {
        return FlameRayEffects.flameVariantCount();
    }

    public static int flameFrameCount() {
        return FlameRayEffects.flameFrameCount();
    }

    public static IIcon flameIcon(int variant, int frame) {
        return FlameRayEffects.flameIcon(variant, frame);
    }

    public static int snowVariantCount() {
        return FrostRayEffects.snowVariantCount();
    }

    public static IIcon snowIcon(int variant) {
        return FrostRayEffects.snowIcon(variant);
    }

    @Desugar
    public record Palette(float red, float green, float blue, float fadeRed, float fadeGreen, float fadeBlue) {}

    private ReadySpellParticles() {}
}
