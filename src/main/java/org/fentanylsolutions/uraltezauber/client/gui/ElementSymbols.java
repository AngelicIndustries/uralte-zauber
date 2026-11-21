package org.fentanylsolutions.uraltezauber.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.client.render.SpellColours;
import org.fentanylsolutions.uraltezauber.common.magic.MagicElement;
import org.lwjgl.opengl.GL11;

/** The elements' symbols, drawn white in their atlas and tinted with each element's colour. */
public final class ElementSymbols {

    /** One symbol for each element, in the order of {@link MagicElement}. */
    private static final ResourceLocation ATLAS = new ResourceLocation(
        UralteZauber.MODID,
        "textures/gui/element_symbols.png");

    /** An element's symbol in its colour, {@code size} across. */
    public static void draw(MagicElement element, double x, double y, double size) {
        draw(element, x, y, size, 1, 1);
    }

    /** An element's symbol in its colour darkened to {@code brightness}, at this opacity. */
    public static void draw(MagicElement element, double x, double y, double size, float brightness, float alpha) {
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(ATLAS);
        ChannelIndicator.smooth();
        float[] colour = SpellColours.element(element);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(colour[0] * brightness, colour[1] * brightness, colour[2] * brightness, alpha);
        double count = MagicElement.values().length, u = element.ordinal() / count, width = 1 / count;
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
