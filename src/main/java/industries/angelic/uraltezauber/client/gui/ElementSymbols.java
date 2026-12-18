package industries.angelic.uraltezauber.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.client.render.SpellColours;
import industries.angelic.uraltezauber.common.magic.MagicElement;

/** The elements' symbols, drawn white in their atlas and tinted with each element's colour. */
public final class ElementSymbols {

    /** One symbol for each element, in the order of {@link MagicElement}. */
    private static final ResourceLocation ATLAS = new ResourceLocation(
        UralteZauber.MODID,
        "textures/gui/element_symbols.png");
    /** Eldorn's symbol in its two halves, the bolt and the flame, each tinted with its own colour. */
    private static final ResourceLocation ELDORN = new ResourceLocation(
        UralteZauber.MODID,
        "textures/gui/element_symbols_eldorn.png");

    /** An element's symbol in its colour, {@code size} across. */
    public static void draw(MagicElement element, double x, double y, double size) {
        draw(element, x, y, size, 1, 1);
    }

    /** An element's symbol in its colour darkened to {@code brightness}, at this opacity. */
    public static void draw(MagicElement element, double x, double y, double size, float brightness, float alpha) {
        if (element == MagicElement.ELDORN) {
            // The bolt electric, the flame in Eldorn's fire
            cell(ELDORN, 0, 2, SpellColours.electric(), x, y, size, brightness, alpha);
            cell(ELDORN, 1, 2, SpellColours.element(element), x, y, size, brightness, alpha);
            return;
        }
        cell(
            ATLAS,
            element.ordinal(),
            MagicElement.values().length,
            SpellColours.element(element),
            x,
            y,
            size,
            brightness,
            alpha);
    }

    private static void cell(ResourceLocation atlas, int index, int count, float[] colour, double x, double y,
        double size, float brightness, float alpha) {
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(atlas);
        ChannelIndicator.smooth();
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(colour[0] * brightness, colour[1] * brightness, colour[2] * brightness, alpha);
        double u = (double) index / count, width = 1.0 / count;
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.addVertexWithUV(x, y + size, 0, u, 1);
        t.addVertexWithUV(x + size, y + size, 0, u + width, 1);
        t.addVertexWithUV(x + size, y, 0, u + width, 0);
        t.addVertexWithUV(x, y, 0, u, 0);
        t.draw();
        GL11.glColor4f(1, 1, 1, 1);
    }

    private ElementSymbols() {}
}
