package org.fentanylsolutions.uraltezauber.client.gui;

import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.api.spell.casting.ContinuousSpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spellbook.SpellBookData;
import org.fentanylsolutions.uraltezauber.client.render.SpellColours;
import org.fentanylsolutions.uraltezauber.common.casting.SpellCasting;
import org.fentanylsolutions.uraltezauber.common.magic.ChannelProfile;
import org.fentanylsolutions.uraltezauber.common.magic.ChanneledSpells;
import org.fentanylsolutions.uraltezauber.common.magic.MagicElement;
import org.fentanylsolutions.uraltezauber.common.player.SpellDiscovery;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.spell.SpellTranslations;
import org.fentanylsolutions.uraltezauber.common.world.SpellGlyphData;
import org.fentanylsolutions.uraltezauber.config.ClientConfig;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class GuiSpellBook extends GuiScreen {

    private static final int WIDTH = 288;
    private static final int HEIGHT = 180;
    private static final int TEXTURE_WIDTH = 512;
    private static final int TEXTURE_HEIGHT = 256;

    private final ResourceLocation spellId;
    private final SpellDefinition definition;

    public GuiSpellBook(ItemStack stack) {
        spellId = SpellBookData.getSpellId(stack);
        definition = spellId == null ? null
            : SpellDataManager.current()
                .get(spellId);
    }

    @Override
    public void initGui() {
        super.initGui();
        mc.getSoundHandler()
            .playSound(
                PositionedSoundRecord.func_147674_a(new ResourceLocation(UralteZauber.MODID, "misc.book_open"), 1.0F));
    }

    private void drawBook(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        int left = width / 2 - WIDTH / 2;
        int top = height / 2 - HEIGHT / 2;
        drawSpellIllustration(left, top);
        mc.getTextureManager()
            .bindTexture(bookTexture());
        GL11.glColor4f(1, 1, 1, 1);
        drawTexturedQuad(left, top, WIDTH, HEIGHT, 0, 0, WIDTH, HEIGHT, TEXTURE_WIDTH, TEXTURE_HEIGHT);
        drawSpellInformation(left, top);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return ClientConfig.booksPauseGame;
    }

    private void drawSpellIllustration(int left, int top) {
        ResourceLocation texture = isDiscovered() && spellId != null
            ? new ResourceLocation(spellId.getResourceDomain(), "textures/spells/" + spellId.getResourcePath() + ".png")
            : new ResourceLocation(UralteZauber.MODID, "textures/spells/none.png");
        mc.getTextureManager()
            .bindTexture(texture);
        GL11.glColor4f(1, 1, 1, 1);
        drawTexturedQuad(left + 146, top + 20, 128, 128, 0, 0, 32, 32, 32, 32);
    }

    private void drawSpellInformation(int left, int top) {
        hovers.clear();
        if (definition == null || spellId == null) {
            fontRendererObj.drawSplitString(
                StatCollector.translateToLocal("item.uraltezauber.spell_book.invalid"),
                left + 17,
                top + 15,
                118,
                0);
            return;
        }

        boolean discovered = isDiscovered();
        int x = left + 17;
        MagicElement element = MagicElement.of(definition.getElement());
        // The name in its element's colour, the element's symbol after it, naming it when pointed at
        if (discovered) {
            String name = SpellTranslations.displayName(spellId);
            drawShadowed(name, x, top + 15, SpellColours.rgb(element));
            int symbolX = x + fontRendererObj.getStringWidth(name) + 4, symbolY = top + 19 - SYMBOL / 2;
            ElementSymbols.draw(element, symbolX, symbolY, SYMBOL);
            String elementName = StatCollector
                .translateToLocal("uraltezauber.magic_element." + element.getSerializedName());
            hovers.add(new Hover(symbolX, symbolY, SYMBOL, SYMBOL, textTooltip(elementName)));
        } else {
            String glyphs = SpellGlyphData.getClientName(spellId);
            mc.standardGalacticFontRenderer.drawString(glyphs, x, top + 15, 0);
            fontRendererObj
                .drawString("?", x + mc.standardGalacticFontRenderer.getStringWidth(glyphs) + 4, top + 15, 0x777777);
        }
        // The type smaller, under the name
        GL11.glPushMatrix();
        GL11.glTranslatef(x, top + 26, 0);
        GL11.glScalef(TYPE_SCALE, TYPE_SCALE, 1);
        fontRendererObj.drawString(
            StatCollector.translateToLocal(
                "spell_type.uraltezauber." + definition.getType()
                    .getSerializedName()),
            0,
            0,
            0x777777);
        GL11.glPopMatrix();

        // Below the page's rule
        ChannelProfile profile = ChanneledSpells.get(spellId);
        int y = top + 45;
        if (profile == null) y = drawWandManaLines(discovered, x, y);
        else if (discovered) {
            fontRendererObj.drawString(
                StatCollector.translateToLocalFormatted(
                    "gui.uraltezauber.spell_book.base_cost",
                    ChannelProfile.number(profile.cost(0))),
                x,
                y,
                0);
            y += 11;
            if (profile.sustained()) {
                fontRendererObj.drawString(
                    StatCollector.translateToLocalFormatted(
                        "gui.uraltezauber.spell_book.base_upkeep",
                        ChannelProfile.number(profile.upkeep(0))),
                    x,
                    y,
                    0);
                y += 11;
            }
            y += 3;
            for (int i = 0; i < profile.propertyCount(); i++) {
                if (!profile.property(i)
                    .grows()) continue;
                drawPropertyRow(profile, i, x, y);
                y += PROPERTY_ROW;
            }
        }

        String description = discovered ? SpellTranslations.description(spellId)
            : SpellGlyphData.getClientDescription(spellId);
        FontRenderer descriptionFont = discovered ? fontRendererObj : mc.standardGalacticFontRenderer;
        descriptionFont.drawSplitString(description, x, Math.max(top + 83, y + 4), 118, 0);
    }

    /** Text in a colour over a grey shadow, so a bright colour reads on the page. */
    private void drawShadowed(String text, int x, int y, int colour) {
        fontRendererObj.drawString(text, x + 1, y + 1, NAME_SHADOW);
        fontRendererObj.drawString(text, x, y, colour);
    }

    /** A spell of wand mana: its tier, element and mana cost, as before the new magic. */
    private int drawWandManaLines(boolean discovered, int x, int y) {
        String unknown = StatCollector.translateToLocal("gui.uraltezauber.spell_book.unknown");
        fontRendererObj.drawString(
            StatCollector.translateToLocalFormatted(
                "gui.uraltezauber.spell_book.tier",
                StatCollector.translateToLocal(
                    "tier.uraltezauber." + definition.getTier()
                        .getSerializedName())),
            x,
            y,
            0);
        fontRendererObj.drawString(
            StatCollector.translateToLocalFormatted(
                "gui.uraltezauber.spell_book.element",
                discovered ? StatCollector.translateToLocal(
                    "element.uraltezauber." + definition.getElement()
                        .getSerializedName())
                    : unknown),
            x,
            y + 12,
            0);
        String mana = discovered ? Integer.toString(definition.getManaCost()) : unknown;
        String manaKey = SpellCasting.behaviors()
            .get(definition.getBehaviorId()) instanceof ContinuousSpellBehavior
                ? "gui.uraltezauber.spell_book.mana_per_second"
                : "gui.uraltezauber.spell_book.mana";
        fontRendererObj.drawString(StatCollector.translateToLocalFormatted(manaKey, mana), x, y + 24, 0);
        // The description where it always stood
        return y + 34;
    }

    /**
     * A property: its weakest value, its icon and its cap, or "∞" for one that grows without, the icons in a column.
     * Pointed at, it names the property and charts it against the mana.
     */
    private void drawPropertyRow(ChannelProfile profile, int index, int x, int y) {
        ChannelProfile.Property property = profile.property(index);
        String min = property.brief(property.base()), max = property.capped() ? property.brief(property.cap()) : "∞";
        int iconX = x + MIN_COLUMN;
        fontRendererObj.drawString(min, iconX - 3 - fontRendererObj.getStringWidth(min), y + 2, 0);
        ChannelIndicator.drawStatIcon(mc, property, property.base(), iconX, y, PROPERTY_ICON, INK);
        fontRendererObj.drawString(max, iconX + PROPERTY_ICON + 3, y + 2, 0);
        // A point at each notch: past the cap for a little, or over four doublings for a property without one
        double perNotch = ChannelProfile.doublings(1);
        int last = property.capped()
            ? (int) Math.ceil((property.cap() - property.base()) / property.perDoubling() / perNotch) + 2
            : (int) Math.ceil(4 / perNotch);
        last = Math.max(1, Math.min(ChannelProfile.MAX_NOTCH, last));
        double[] mana = new double[last + 1], values = new double[last + 1];
        for (int notch = 0; notch <= last; notch++) {
            mana[notch] = profile.cost(notch);
            values[notch] = profile.value(index, notch);
        }
        String name = StatCollector.translateToLocal("uraltezauber.channel." + property.key() + ".name");
        hovers.add(new Hover(x, y - 1, 118, PROPERTY_ROW, propertyTooltip(name, property, mana, values)));
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawBook(mouseX, mouseY, partialTicks);
        for (Hover hover : hovers) if (hover.contains(mouseX, mouseY)) {
            hover.tooltip.draw(mouseX, mouseY);
            break;
        }
    }

    private void textTooltip(String text, int mouseX, int mouseY) {
        func_146283_a(java.util.Collections.singletonList(text), mouseX, mouseY);
    }

    private Tooltip textTooltip(String text) {
        return (mouseX, mouseY) -> textTooltip(text, mouseX, mouseY);
    }

    /**
     * The property's name, and a chart of it against the mana: mana along the bottom from nothing, the property up the
     * left from nothing, a point at each notch of the dial.
     */
    private Tooltip propertyTooltip(String name, ChannelProfile.Property property, double[] mana, double[] values) {
        return (mouseX, mouseY) -> drawChartTooltip(name, property, mana, values, mouseX, mouseY);
    }

    private void drawChartTooltip(String name, ChannelProfile.Property property, double[] mana, double[] values,
        int mouseX, int mouseY) {
        int last = mana.length - 1;
        double right = niceCeiling(mana[last]), across = right / niceTicks(right);
        // A count or a level is marked at each whole number; anything else at round amounts
        double highest = values[last];
        double top = property.isWhole() ? Math.max(1, highest) : niceCeiling(highest);
        double up = property.isWhole() ? 1 : top / niceTicks(top);
        int labels = 0;
        for (double value = 0; value <= top + 1.0E-9; value += up)
            labels = Math.max(labels, small(property.brief(value)));
        String axisTitle = StatCollector.translateToLocal("gui.uraltezauber.spell_book.mana_axis");
        int axisX = labels + 3;
        int width = Math.max(
            axisX + CHART_WIDTH + small(ChannelProfile.number(right)) / 2 + 1,
            fontRendererObj.getStringWidth(name));
        int height = 10 + 4 + CHART_HEIGHT + 4 + 7 + 7;
        int x = mouseX + 12, y = mouseY - 12;
        if (x + width + 4 > this.width) x = mouseX - 16 - width;
        if (y + height + 6 > this.height) y = this.height - height - 6;
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        zLevel = 300;
        drawTooltipBox(x, y, width, height);
        fontRendererObj.drawStringWithShadow(name, x, y, 0xFFFFFF);

        int plotLeft = x + axisX, plotTop = y + 14, plotBottom = plotTop + CHART_HEIGHT,
            plotRight = plotLeft + CHART_WIDTH;
        // Mana along the bottom: a gridline and a label at each round amount, from nothing to past the dearest notch
        for (double value = 0; value <= right + 1.0E-9; value += across) {
            int lineX = (int) Math.round(chartX(plotLeft, value, right));
            drawRect(lineX, plotTop, lineX + 1, plotBottom, value == 0 ? AXIS : GRID);
            drawRect(lineX, plotBottom, lineX + 1, plotBottom + 2, AXIS);
            String label = ChannelProfile.number(value);
            drawSmall(label, lineX - small(label) / 2, plotBottom + 3, 0xAAAAAA);
        }
        drawRect(plotLeft, plotBottom, plotRight + 1, plotBottom + 1, AXIS);
        drawSmall(axisTitle, plotLeft + (CHART_WIDTH - small(axisTitle)) / 2, plotBottom + 10, 0xAAAAAA);
        // The property up the left, labelled as the player reads it
        for (double value = up; value <= top + 1.0E-9; value += up) {
            int tickY = (int) Math.round(chartY(plotBottom, value, top));
            drawRect(plotLeft - 2, tickY, plotLeft, tickY + 1, AXIS);
            drawRect(plotLeft, tickY, plotRight, tickY + 1, GRID);
            String label = property.brief(value);
            drawSmall(label, plotLeft - 3 - small(label), tickY - 2, 0xAAAAAA);
        }
        // Each notch at its mana, joined, in the element's colour
        float[] colour = SpellColours.element(MagicElement.of(definition.getElement()));
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glLineWidth(2);
        Tessellator t = Tessellator.instance;
        t.startDrawing(GL11.GL_LINE_STRIP);
        t.setColorRGBA_F(colour[0], colour[1], colour[2], 1);
        for (int notch = 0; notch <= last; notch++)
            t.addVertex(chartX(plotLeft, mana[notch], right), chartY(plotBottom, values[notch], top), zLevel);
        t.draw();
        GL11.glLineWidth(1);
        // A dot at each notch, whichever way round a fan winds
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT);
        GL11.glDisable(GL11.GL_CULL_FACE);
        for (int notch = 0; notch <= last; notch++) {
            double px = chartX(plotLeft, mana[notch], right), py = chartY(plotBottom, values[notch], top);
            t.startDrawing(GL11.GL_TRIANGLE_FAN);
            t.setColorRGBA_F(colour[0], colour[1], colour[2], 1);
            t.addVertex(px, py, zLevel);
            for (int i = 0; i <= POINT_SEGMENTS; i++) {
                double angle = -Math.PI * 2 * i / POINT_SEGMENTS;
                t.addVertex(px + Math.cos(angle) * POINT_RADIUS, py + Math.sin(angle) * POINT_RADIUS, zLevel);
            }
            t.draw();
        }
        GL11.glPopAttrib();
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        zLevel = 0;
        GL11.glEnable(GL11.GL_DEPTH_TEST);
    }

    private static double chartX(int plotLeft, double mana, double right) {
        return plotLeft + CHART_WIDTH * mana / right;
    }

    private static double chartY(int plotBottom, double value, double top) {
        return plotBottom - CHART_HEIGHT * value / top;
    }

    /** A round amount at or above {@code value}: 1, 2, 2.5 or 5 times a power of ten. */
    static double niceCeiling(double value) {
        if (value <= 0) return 1;
        double power = Math.pow(10, Math.floor(Math.log10(value)));
        for (double step : new double[] { 1, 2, 2.5, 5, 10 }) if (step * power >= value - 1.0E-9) return step * power;
        return 10 * power;
    }

    /** How many even parts to mark a round amount in, so that each mark falls on a round number. */
    static int niceTicks(double top) {
        double lead = top / Math.pow(10, Math.floor(Math.log10(top)));
        return Math.abs(lead - 2) < 1.0E-9 ? 4 : 5;
    }

    private int small(String text) {
        return (int) Math.ceil(fontRendererObj.getStringWidth(text) * SMALL);
    }

    private void drawSmall(String text, int x, int y, int colour) {
        GL11.glPushMatrix();
        GL11.glTranslatef(x, y, zLevel);
        GL11.glScalef(SMALL, SMALL, 1);
        fontRendererObj.drawStringWithShadow(text, 0, 0, colour);
        GL11.glPopMatrix();
    }

    /** A tooltip's box, as vanilla draws one. */
    private void drawTooltipBox(int x, int y, int width, int height) {
        int background = 0xF0100010, borderTop = 0x505000FF,
            borderBottom = (borderTop & 0xFEFEFE) >> 1 | borderTop & 0xFF000000;
        drawGradientRect(x - 3, y - 4, x + width + 3, y - 3, background, background);
        drawGradientRect(x - 3, y + height + 3, x + width + 3, y + height + 4, background, background);
        drawGradientRect(x - 3, y - 3, x + width + 3, y + height + 3, background, background);
        drawGradientRect(x - 4, y - 3, x - 3, y + height + 3, background, background);
        drawGradientRect(x + width + 3, y - 3, x + width + 4, y + height + 3, background, background);
        drawGradientRect(x - 3, y - 2, x - 2, y + height + 2, borderTop, borderBottom);
        drawGradientRect(x + width + 2, y - 2, x + width + 3, y + height + 2, borderTop, borderBottom);
        drawGradientRect(x - 3, y - 3, x + width + 3, y - 2, borderTop, borderTop);
        drawGradientRect(x - 3, y + height + 2, x + width + 3, y + height + 3, borderBottom, borderBottom);
    }

    /** Somewhere on the page that shows a tooltip when pointed at. */
    private static final class Hover {

        private final int x, y, width, height;
        private final Tooltip tooltip;

        private Hover(int x, int y, int width, int height, Tooltip tooltip) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.tooltip = tooltip;
        }

        private boolean contains(int mouseX, int mouseY) {
            return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
        }
    }

    private interface Tooltip {

        void draw(int mouseX, int mouseY);
    }

    private boolean isDiscovered() {
        EntityPlayer player = mc.thePlayer;
        return spellId != null && SpellDiscovery.isVisibleTo(player, spellId);
    }

    private ResourceLocation bookTexture() {
        SpellTier tier = definition == null ? SpellTier.NOVICE : definition.getTier();
        return new ResourceLocation(UralteZauber.MODID, "textures/gui/spell_book_" + tier.getSerializedName() + ".png");
    }

    /**
     * The element symbol after the name; a property row's height, its icon, and the column its weakest value ends in;
     * how small the spell type is; and the ink the icons are drawn in.
     */
    private static final int SYMBOL = 12, PROPERTY_ROW = 13, PROPERTY_ICON = 11, MIN_COLUMN = 30;
    private static final float TYPE_SCALE = 0.75F, SMALL = 0.75F;
    /** The shadow under the spell's name. */
    private static final int NAME_SHADOW = 0x555555;
    /** The plot in a property's tooltip, and the colours of its axes and gridlines. */
    private static final int CHART_WIDTH = 100, CHART_HEIGHT = 44, AXIS = 0xFF8A8F9A, GRID = 0x30FFFFFF,
        POINT_SEGMENTS = 12;
    private static final double POINT_RADIUS = 1.75;
    private static final float[] INK = { 0.22F, 0.18F, 0.14F };
    /** Where the page's tooltips are, found as it is drawn. */
    private final java.util.List<Hover> hovers = new java.util.ArrayList<>();

    private static void drawTexturedQuad(float x, float y, float width, float height, float u, float v, float uWidth,
        float vHeight, float textureWidth, float textureHeight) {
        float minimumU = u / textureWidth;
        float maximumU = (u + uWidth) / textureWidth;
        float minimumV = v / textureHeight;
        float maximumV = (v + vHeight) / textureHeight;
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.addVertexWithUV(x, y + height, 0, minimumU, maximumV);
        tessellator.addVertexWithUV(x + width, y + height, 0, maximumU, maximumV);
        tessellator.addVertexWithUV(x + width, y, 0, maximumU, minimumV);
        tessellator.addVertexWithUV(x, y, 0, minimumU, minimumV);
        tessellator.draw();
    }

}
