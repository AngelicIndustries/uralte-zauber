package industries.angelic.uraltezauber.client.gui;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;

import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.SpellTier;
import industries.angelic.uraltezauber.api.spell.casting.ContinuousSpellBehavior;
import industries.angelic.uraltezauber.api.spellbook.SpellBookData;
import industries.angelic.uraltezauber.client.render.SpellColours;
import industries.angelic.uraltezauber.common.casting.SpellCasting;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.ChanneledSpells;
import industries.angelic.uraltezauber.common.magic.MagicElement;
import industries.angelic.uraltezauber.common.player.SpellDiscovery;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;
import industries.angelic.uraltezauber.common.spell.SpellTranslations;
import industries.angelic.uraltezauber.common.world.SpellGlyphData;
import industries.angelic.uraltezauber.config.ClientConfig;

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

    /** Embedded previews share the journal's origin, tabs and navigation. */
    void drawSpread(int left, int top, int screenWidth, int screenHeight) {
        mc = net.minecraft.client.Minecraft.getMinecraft();
        fontRendererObj = mc.fontRenderer;
        width = screenWidth;
        height = screenHeight;
        drawSpellIllustration(left, top);
        mc.getTextureManager()
            .bindTexture(bookTexture());
        GL11.glColor4f(1, 1, 1, 1);
        drawTexturedQuad(left, top, WIDTH, HEIGHT, 0, 0, WIDTH, HEIGHT, TEXTURE_WIDTH, TEXTURE_HEIGHT);
        drawSpellInformation(left, top);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        // The inventory key closes the book, as it closes inventories
        super.keyTyped(
            typedChar,
            keyCode == mc.gameSettings.keyBindInventory.getKeyCode() ? Keyboard.KEY_ESCAPE : keyCode);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return ClientConfig.booksPauseGame;
    }

    /** Project a single printed leaf into the open book. The binding supplies its own leather and page edges. */
    public void printLeaf(boolean right, boolean detail) {
        mc = net.minecraft.client.Minecraft.getMinecraft();
        fontRendererObj = mc.fontRenderer;
        if (right) drawSpellIllustration(-144, 0);
        mc.getTextureManager()
            .bindTexture(bookTexture());
        GL11.glColor4f(1, 1, 1, 1);
        drawTexturedQuad(right ? 0 : 8, 8, 136, 164, right ? 144 : 8, 8, 136, 164, TEXTURE_WIDTH, TEXTURE_HEIGHT);
        if (!right && detail) drawSpellInformation(0, 0);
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
        // The name in its colour (an electric or a fire one for Eldorn), the element's symbol after it, naming it when
        // pointed at
        if (discovered) {
            String name = SpellTranslations.displayName(spellId);
            drawShadowed(name, x, top + 15, SpellColours.rgb(spellId));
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
        if (profile != null && discovered) {
            // A held spell can require much more flux than it actually draws.
            int at = x;
            if (!profile.continuous()) at = costEntry(at, y, "cost", profile.cost(0)) + COST_GAP;
            else if (profile.requiredFlux(0) > profile.cost(0) / profile.formationTicks())
                at = costEntry(at, y, "flux", profile.requiredFlux(0)) + COST_GAP;
            double upkeep = profile.continuous() ? profile.cost(0) : profile.sustained() ? profile.upkeep(0) : 0;
            if (upkeep > 0) {
                String kind = profile.continuous() ? "held" : "standing";
                // Onto the next line when both do not fit on one
                if (at > x && at + entryWidth("upkeep", upkeep) > x + PAGE_WIDTH) {
                    at = x;
                    y += 11;
                }
                costEntry(at, y, kind, upkeep);
            }
            y += 11;
            // The icons, then the description, each the same gap below what is above it
            y = drawGrowthIcons(profile, x, y - 11 + TEXT_HEIGHT + BLOCK_GAP);
        } else {
            if (profile == null) y = drawWandManaLines(discovered, x, y);
            // The description where it always stood
            y = Math.max(top + 83, y + 4);
        }

        String description = discovered ? SpellTranslations.description(spellId)
            : SpellGlyphData.getClientDescription(spellId);
        FontRenderer descriptionFont = discovered ? fontRendererObj : mc.standardGalacticFontRenderer;
        // A description too long for the page is written smaller rather than run off it
        int bottom = top + HEIGHT - PAGE_MARGIN;
        float scale = descriptionFont.listFormattedStringToWidth(description, PAGE_WIDTH)
            .size() * descriptionFont.FONT_HEIGHT <= bottom - y ? 1 : SMALL;
        GL11.glPushMatrix();
        GL11.glTranslatef(x, y, 0);
        GL11.glScalef(scale, scale, 1);
        descriptionFont.drawSplitString(description, 0, 0, Math.round(PAGE_WIDTH / scale), 0);
        GL11.glPopMatrix();
    }

    /**
     * A cost on the page: its icon and its value, the cost of a cast or of keeping one up. Pointed at, it tells what
     * the mana pays for. Returns where the entry ends.
     */
    private int costEntry(int x, int y, String kind, double mana) {
        boolean rate = kind.equals("standing") || kind.equals("held");
        String key = rate ? "upkeep" : kind;
        String icon = kind.equals("flux") ? "strength" : key;
        ChannelIndicator.drawSheetIcon(mc, icon, x, y - 1, COST_ICON, INK);
        String label = StatCollector
            .translateToLocalFormatted("gui.uraltezauber.spell_book." + key, ChannelProfile.number(mana));
        fontRendererObj.drawString(label, x + COST_ICON + 2, y, 0);
        int end = x + COST_ICON + 2 + fontRendererObj.getStringWidth(label);
        // The projected pages have no mouse and need none of the tooltip charts.
        if (width == 0) return end;
        String text = StatCollector.translateToLocalFormatted(
            "gui.uraltezauber.spell_book." + (rate ? "upkeep_" + kind : key + "_tooltip"),
            ChannelProfile.number(mana));
        List<String> lines = fontRendererObj.listFormattedStringToWidth(text, 160);
        Tooltip tooltip = (mouseX, mouseY) -> func_146283_a(lines, mouseX, mouseY);
        // An upkeep charts what it comes to at each notch of the dial
        if (rate) tooltip = upkeepChart(kind.equals("held"));
        hovers.add(new Hover(x - 1, y - 2, end - x + 2, COST_ICON + 2, tooltip));
        return end;
    }

    /**
     * The upkeep a second, notch by notch: for a spell that stands, against the mana that raised it; for a held one,
     * whose upkeep the dial alone sets, against the notch.
     */
    private Tooltip upkeepChart(boolean held) {
        ChannelProfile profile = ChanneledSpells.get(spellId);
        int top = profile.topNotch();
        // Past the last notch that buys anything, or over four doublings of a spell that grows without end
        int last = top < ChannelProfile.MAX_NOTCH ? top + 2 : (int) Math.ceil(4 / ChannelProfile.doublings(1));
        last = Math.max(1, Math.min(ChannelProfile.MAX_NOTCH, last));
        double[] across = new double[last + 1], upkeep = new double[last + 1];
        for (int notch = 0; notch <= last; notch++) {
            across[notch] = held ? notch : profile.cost(notch);
            upkeep[notch] = held ? profile.cost(notch) : profile.upkeep(notch);
        }
        // The heading says it all; the line needs no list beneath it
        List<Series> series = new ArrayList<>();
        series.add(new Series("", null, upkeep));
        String heading = StatCollector
            .translateToLocalFormatted("gui.uraltezauber.spell_book.upkeep_chart", ChannelProfile.number(upkeep[0]));
        // Two kinds of mana meet here: what the cast takes along the bottom, what it costs a second up the side
        String axis = StatCollector.translateToLocal(
            held ? "gui.uraltezauber.spell_book.notch_axis" : "gui.uraltezauber.spell_book.base_mana_axis");
        String valueAxis = StatCollector.translateToLocal("gui.uraltezauber.spell_book.per_second_axis");
        return (mouseX, mouseY) -> drawChartTooltip(
            heading,
            ChannelProfile::number,
            false,
            axis,
            valueAxis,
            across,
            series,
            mouseX,
            mouseY);
    }

    /** How wide a cost entry is, its icon and its words. */
    private int entryWidth(String key, double mana) {
        return COST_ICON + 2
            + fontRendererObj.getStringWidth(
                StatCollector
                    .translateToLocalFormatted("gui.uraltezauber.spell_book." + key, ChannelProfile.number(mana)));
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
     * A line of icons, one for each thing the spell grows, centred, wrapping when the page is full. Pointed at, each
     * names what grows, from its weakest to its cap, and charts it against the mana. Returns where the text below
     * starts, the same gap below the icons as they stand below the text above them.
     */
    private int drawGrowthIcons(ChannelProfile profile, int x, int y) {
        List<ChannelProfile.Row> rows = profile.rows();
        if (rows.isEmpty()) return y;
        int[] widths = new int[rows.size()];
        for (int r = 0; r < rows.size(); r++) widths[r] = (int) Math.ceil(
            ChannelIndicator.rowIconsWidth(
                profile,
                rows.get(r),
                profile.property(
                    rows.get(r)
                        .main())
                    .base(),
                GROWTH_ICON,
                null));
        // Each line as many icons as fit, centred on the page
        for (int first = 0; first < rows.size();) {
            int last = first, width = widths[first];
            while (last + 1 < rows.size() && width + GROWTH_GAP + widths[last + 1] <= PAGE_WIDTH)
                width += GROWTH_GAP + widths[++last];
            int at = x + (PAGE_WIDTH - width) / 2;
            for (int r = first; r <= last; r++) {
                ChannelProfile.Row row = rows.get(r);
                ChannelIndicator.drawRowIcons(
                    mc,
                    profile,
                    row,
                    profile.property(row.main())
                        .base(),
                    at,
                    y,
                    GROWTH_ICON,
                    1,
                    INK,
                    null);
                if (this.width > 0)
                    hovers.add(new Hover(at - 2, y - 2, widths[r] + 4, GROWTH_ICON + 4, rowTooltip(profile, row)));
                at += widths[r] + GROWTH_GAP;
            }
            first = last + 1;
            y += GROWTH_ROW;
        }
        return y - GROWTH_ROW + GROWTH_ICON + BLOCK_GAP;
    }

    /** The tooltip of a line: each property in it, from its weakest to its cap, and those read alike charted. */
    private Tooltip rowTooltip(ChannelProfile profile, ChannelProfile.Row row) {
        ChannelProfile.Property main = profile.property(row.main());
        // A point at each notch: past the cap for a little, or over four doublings for a property without one
        double perNotch = ChannelProfile.doublings(1);
        int last = main.capped() ? (int) Math.ceil((main.cap() - main.base()) / main.perDoubling() / perNotch) + 2
            : (int) Math.ceil(4 / perNotch);
        last = Math.max(1, Math.min(ChannelProfile.MAX_NOTCH, last));
        double[] mana = new double[last + 1];
        for (int notch = 0; notch <= last; notch++) mana[notch] = profile.cost(notch);
        List<Series> series = new ArrayList<>();
        for (int index : row.members()) {
            ChannelProfile.Property property = profile.property(index);
            double[] values = null;
            if (property.icon()
                .equals(main.icon())) {
                values = new double[last + 1];
                for (int notch = 0; notch <= last; notch++) values[notch] = profile.value(index, notch);
            }
            String name = StatCollector.translateToLocal("uraltezauber.channel." + property.key() + ".name"),
                range = property.brief(property.base()) + " → "
                    + (property.capped() ? property.brief(property.cap()) : "∞");
            series.add(new Series(name, name + ": " + range, values));
        }
        // A line of one property named as the line is needs no list beneath its name
        String title = row.name();
        if (series.size() == 1 && series.get(0).name.equals(title)) {
            title = series.get(0).text;
            series.set(0, new Series(series.get(0).name, null, series.get(0).values));
        }
        String heading = title;
        return (mouseX, mouseY) -> drawChartTooltip(heading, main, mana, series, mouseX, mouseY);
    }

    /**
     * One property in a line's tooltip: its name, its line of text (none when the heading says it), and its value at
     * each notch when it is charted.
     */
    private static final class Series {

        private final String name, text;
        private final double[] values;

        private Series(String name, String text, double[] values) {
            this.name = name;
            this.text = text;
            this.values = values;
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawSpread(width / 2 - WIDTH / 2, height / 2 - HEIGHT / 2, width, height);
        super.drawScreen(mouseX, mouseY, partialTicks);
        drawHints(mouseX, mouseY);
    }

    void drawHints(int mouseX, int mouseY) {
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
     * A heading, each property of a line that it doesn't name, and a chart of them against the mana: mana along the
     * bottom from nothing, the property up the left from nothing, a point at each notch of the dial.
     */
    private void drawChartTooltip(String name, ChannelProfile.Property property, double[] mana, List<Series> series,
        int mouseX, int mouseY) {
        drawChartTooltip(
            name,
            property::brief,
            property.isWhole(),
            StatCollector.translateToLocal("gui.uraltezauber.spell_book.mana_axis"),
            null,
            mana,
            series,
            mouseX,
            mouseY);
    }

    /**
     * As above, its values written by {@code label}, marked at each whole number when {@code whole}, and titled up the
     * side by {@code valueTitle} when it is given.
     */
    private void drawChartTooltip(String name, java.util.function.DoubleFunction<String> label, boolean whole,
        String axisTitle, String valueTitle, double[] mana, List<Series> series, int mouseX, int mouseY) {
        int last = mana.length - 1;
        double right = niceCeiling(mana[last]), across = right / niceTicks(right);
        // A count or a level is marked at each whole number; anything else at round amounts
        double highest = 0;
        for (Series one : series) if (one.values != null) highest = Math.max(highest, one.values[last]);
        List<Series> listed = new ArrayList<>();
        for (Series one : series) if (one.text != null) listed.add(one);
        double top = whole ? wholeTop(highest) : niceCeiling(highest);
        double up = whole ? wholeStep(top) : top / niceTicks(top);
        int labels = 0;
        for (double value = 0; value <= top + 1.0E-9; value += up) labels = Math.max(labels, small(label.apply(value)));
        int axisX = labels + 3;
        int width = Math.max(
            axisX + CHART_WIDTH + small(ChannelProfile.number(right)) / 2 + 1,
            fontRendererObj.getStringWidth(name));
        for (Series one : listed) width = Math.max(width, small(one.text));
        int listHeight = listed.size() * 8 + (valueTitle == null ? 0 : 7);
        if (valueTitle != null) width = Math.max(width, small(valueTitle));
        int height = 10 + listHeight + 4 + CHART_HEIGHT + 4 + 7 + 7;
        int x = mouseX + 12, y = mouseY - 12;
        if (x + width + 4 > this.width) x = mouseX - 16 - width;
        if (y + height + 6 > this.height) y = this.height - height - 6;
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        zLevel = 300;
        drawTooltipBox(x, y, width, height);
        fontRendererObj.drawStringWithShadow(name, x, y, 0xFFFFFF);
        float[] colour = SpellColours.colour(definition.getId());
        // Each property in the line, in the colour of its points; one not charted in grey
        for (int i = 0; i < listed.size(); i++) {
            Series one = listed.get(i);
            float[] shade = shade(colour, chartedIndex(series, one));
            int rgb = one.values == null ? 0xAAAAAA
                : Math.round(shade[0] * 255) << 16 | Math.round(shade[1] * 255) << 8 | Math.round(shade[2] * 255);
            drawSmall(one.text, x, y + 11 + i * 8, rgb);
        }

        int plotLeft = x + axisX, plotTop = y + 14 + listHeight, plotBottom = plotTop + CHART_HEIGHT,
            plotRight = plotLeft + CHART_WIDTH;
        // Mana along the bottom: a gridline and a label at each round amount, from nothing to past the dearest notch
        for (double value = 0; value <= right + 1.0E-9; value += across) {
            int lineX = (int) Math.round(chartX(plotLeft, value, right));
            drawRect(lineX, plotTop, lineX + 1, plotBottom, value == 0 ? AXIS : GRID);
            drawRect(lineX, plotBottom, lineX + 1, plotBottom + 2, AXIS);
            String amount = ChannelProfile.number(value);
            drawSmall(amount, lineX - small(amount) / 2, plotBottom + 3, 0xAAAAAA);
        }
        drawRect(plotLeft, plotBottom, plotRight + 1, plotBottom + 1, AXIS);
        drawSmall(axisTitle, plotLeft + (CHART_WIDTH - small(axisTitle)) / 2, plotBottom + 10, 0xAAAAAA);
        // The side's title, over its numbers
        if (valueTitle != null) drawSmall(valueTitle, x, plotTop - 9, 0xAAAAAA);
        // The property up the left, labelled as the player reads it
        for (double value = up; value <= top + 1.0E-9; value += up) {
            int tickY = (int) Math.round(chartY(plotBottom, value, top));
            drawRect(plotLeft - 2, tickY, plotLeft, tickY + 1, AXIS);
            drawRect(plotLeft, tickY, plotRight, tickY + 1, GRID);
            String tick = label.apply(value);
            drawSmall(tick, plotLeft - 3 - small(tick), tickY - 2, 0xAAAAAA);
        }
        // Each notch at its mana, joined, the main property in the element's colour and the rest paler
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        Tessellator t = Tessellator.instance;
        for (int s = series.size() - 1; s >= 0; s--) {
            double[] values = series.get(s).values;
            if (values == null) continue;
            float[] shade = shade(colour, chartedIndex(series, series.get(s)));
            GL11.glLineWidth(2);
            t.startDrawing(GL11.GL_LINE_STRIP);
            t.setColorRGBA_F(shade[0], shade[1], shade[2], 1);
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
                t.setColorRGBA_F(shade[0], shade[1], shade[2], 1);
                t.addVertex(px, py, zLevel);
                for (int i = 0; i <= POINT_SEGMENTS; i++) {
                    double angle = -Math.PI * 2 * i / POINT_SEGMENTS;
                    t.addVertex(px + Math.cos(angle) * POINT_RADIUS, py + Math.sin(angle) * POINT_RADIUS, zLevel);
                }
                t.draw();
            }
            GL11.glPopAttrib();
        }
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        zLevel = 0;
        GL11.glEnable(GL11.GL_DEPTH_TEST);
    }

    /** Which of the charted series this is, from 0 for the main one. */
    private static int chartedIndex(List<Series> series, Series one) {
        int index = 0;
        for (Series other : series) {
            if (other == one) return index;
            if (other.values != null) index++;
        }
        return index;
    }

    /** The colour of the {@code index}th charted series: the element's for the first, then paler towards white. */
    private static float[] shade(float[] colour, int index) {
        float mix = Math.min(0.75F, index * 0.45F);
        return new float[] { colour[0] + (1 - colour[0]) * mix, colour[1] + (1 - colour[1]) * mix,
            colour[2] + (1 - colour[2]) * mix };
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

    /** The top of a chart of whole numbers: each one up to five, then a round amount. */
    static double wholeTop(double highest) {
        return highest <= 5 ? Math.max(1, Math.ceil(highest - 1.0E-9)) : niceCeiling(highest);
    }

    /** The marks of a chart of whole numbers: at each one up to five, then at round whole amounts. */
    static double wholeStep(double top) {
        return top <= 5 ? 1 : Math.max(1, Math.round(top / niceTicks(top)));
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
     * The element symbol after the name; the icons of what grows, the gap between them, the height of their line, and
     * the page's width; how tall a line of text stands, the gap between the blocks of a page, and the margin below
     * them; how small the spell type and a long description are; and the ink the icons are drawn in.
     */
    private static final int SYMBOL = 12, GROWTH_ICON = 13, GROWTH_GAP = 6, GROWTH_ROW = 17, PAGE_WIDTH = 118,
        TEXT_HEIGHT = 8, BLOCK_GAP = 6, PAGE_MARGIN = 14, COST_ICON = 9, COST_GAP = 8;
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

    static void drawTexturedQuad(float x, float y, float width, float height, float u, float v, float uWidth,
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
