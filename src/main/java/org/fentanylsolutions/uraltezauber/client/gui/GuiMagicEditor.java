package org.fentanylsolutions.uraltezauber.client.gui;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.DoubleSupplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.StatCollector;

import org.fentanylsolutions.uraltezauber.common.magic.MagicElement;
import org.fentanylsolutions.uraltezauber.common.magic.MagicKnob;
import org.fentanylsolutions.uraltezauber.common.magic.MagicStats;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.config.MagicConfig;
import org.fentanylsolutions.uraltezauber.config.MagicKnobsConfig;
import org.lwjgl.input.Keyboard;

/**
 * {@code /uzmagic gui}: every one of the player's magic stats on a slider, with a field for an exact value and presets
 * for so many days of full practice, and the big knobs that scale every mage's. Hovering a row explains it, and a
 * right click on it offers to reset it. Edits go to the server as
 * {@code /uzmagic} would
 * send them, so they need the same rights. The game runs on behind it, so the bars show each change as it lands.
 */
public final class GuiMagicEditor extends GuiScreen {

    private static final int PANEL_WIDTH = 392, ROW = 18, BODY = 58, PAD = 10;
    private static final int TAB_MAGE = 1, TAB_ELEMENTS = 2, TAB_KNOBS = 3, DONE = 4, NEUTRAL = 5, KNOBS_AT_1 = 6,
        PRESETS = 10;
    private static final int PANEL = 0xE4101219, EDGE = 0xFF2E3344, TEXT = 0xFFE6E8EE, MUTED = 0xFF969CAE;
    private static final int ACCENT = 0xFF8D76E4, TRACK = 0xFF232733, KNOB = 0xFFF2F2F8, MENU = 0xF2181B24;
    private static final int TOOLTIP_WIDTH = 220, FIELD_HEIGHT = 12;
    /** Ticks between edits sent while a slider is dragged. */
    private static final int DRAG_SEND_INTERVAL = 3;
    /** Ticks a value sent is shown before the server's copy, which follows within a few, is trusted again. */
    private static final int SENT_SHOWN = 12;

    /** Days of full practice the presets lead a new player through. */
    private static final double[] PRESET_DAYS = { 0, 15, 90, 270 };
    /** Which tab was open, kept for the next time the editor opens. */
    private static int tab = TAB_MAGE;

    private final List<Control> controls = new ArrayList<>();
    private int left, top, panelHeight, ticks;
    /** The row a right click opened the reset menu for, and where, or null. */
    private Control menuFor;
    private int menuX, menuY;

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        buttonList.clear();
        controls.clear();
        menuFor = null;
        int rows = switch (tab) {
            case TAB_ELEMENTS -> playable().size();
            case TAB_KNOBS -> MagicKnob.values().length;
            default -> 6;
        };
        panelHeight = BODY + rows * ROW + 34;
        left = (width - PANEL_WIDTH) / 2;
        top = Math.max(4, (height - panelHeight) / 2);

        buttonList.add(new Flat(TAB_MAGE, left + PANEL_WIDTH - PAD - 188, top + 7, 60, "Mage"));
        buttonList.add(new Flat(TAB_ELEMENTS, left + PANEL_WIDTH - PAD - 124, top + 7, 60, "Elements"));
        buttonList.add(new Flat(TAB_KNOBS, left + PANEL_WIDTH - PAD - 60, top + 7, 60, "Knobs"));
        int presetX = left + PAD + 46;
        if (tab == TAB_MAGE) for (int i = 0; i < PRESET_DAYS.length; i++) {
            double days = PRESET_DAYS[i];
            buttonList.add(new Flat(PRESETS + i, presetX, top + 30, 74, days == 0 ? "New" : format(days) + " days"));
            presetX += 78;
        }
        buttonList.add(new Flat(DONE, left + PANEL_WIDTH - PAD - 60, top + panelHeight - 22, 60, "Done"));

        int y = top + BODY;
        if (tab == TAB_ELEMENTS) {
            buttonList.add(new Flat(NEUTRAL, left + PAD, top + panelHeight - 22, 100, "All neutral"));
            for (MagicElement element : playable()) {
                String name = element.getSerializedName();
                int x = left + PAD + 62;
                controls.add(
                    new Control(
                        x,
                        y,
                        232,
                        70,
                        true,
                        0.05,
                        20,
                        () -> stats().getAffinity(element),
                        "set",
                        "affinity",
                        name).described(
                            StatCollector.translateToLocal(element.getTranslationKey()),
                            () -> affinityTooltip(element),
                            () -> 1));
                y += ROW;
            }
        } else if (tab == TAB_KNOBS) {
            buttonList.add(new Flat(KNOBS_AT_1, left + PAD, top + panelHeight - 22, 100, "All at 1"));
            for (MagicKnob knob : MagicKnob.values()) {
                controls.add(
                    new Control(left + PAD + 80, y, 214, 70, true, 0.1, 10, knob::get, "knob", knob.getSerializedName())
                        .described(
                            StatCollector.translateToLocal(knob.getTranslationKey()) + " ×",
                            () -> StatCollector.translateToLocal(knob.getTranslationKey() + ".desc"),
                            () -> 1));
                y += ROW;
            }
        } else {
            mage(y, true, 10, 10000, () -> stats().getCapacity(), "capacity").described(
                "Capacity",
                () -> "The most mana your reserve holds. Drawing mana practises it, and it grows at dawn.",
                () -> MagicConfig.startingReserve * MagicKnobsConfig.reserve);
            mage(y += ROW, false, 0, -1, () -> stats().getReserve(), "reserve").described(
                "Reserve",
                () -> "The mana in your reserve now. Every spell is paid from it; the land refills it, at most your influx each tick.",
                () -> stats().getCapacity());
            mage(y += ROW, true, 0.5, 1000, () -> stats().getOutflux(), "outflux").described(
                "Outflux /t",
                () -> "The most mana a tick you can push out. A spell needing more is not cast. Casting near it practises your channel.",
                () -> MagicConfig.startingOutflux * MagicKnobsConfig.outflux);
            mage(y += ROW, true, 0.005, 30, () -> stats().getInflux(), "influx").described(
                "Influx /t",
                () -> "The most mana a tick your reserve takes in from the land. It grows with your outflux.",
                () -> MagicConfig.startingInflux * MagicKnobsConfig.influx);
            mage(y += ROW, false, 0, -1, () -> stats().getStamina(), "stamina").described(
                "Stamina",
                () -> String.format(
                    Locale.ROOT,
                    "Drawing mana costs it: %s for each outflux's worth. Once it runs out, health pays. It refills after %s s without drawing, and fully after a night slept through.",
                    format(MagicConfig.staminaPerOutflux * MagicKnobsConfig.staminaCost),
                    format(MagicConfig.staminaRegenDelay)),
                () -> stats().getMaxStamina());
            mage(y += ROW, false, 0, -1, () -> stats().getComposure(), "composure").described(
                "Composure",
                () -> String.format(
                    Locale.ROOT,
                    "Below full, it raises stamina costs and misfire chances, up to %s times at none. Deaths nearby, deep darkness and magic hits wear it down; harvests, music and petting restore it.",
                    format(1 + MagicConfig.composureStrain)),
                () -> stats().getMaxComposure());
        }
        for (Control control : controls) buttonList.add(control.slider);
    }

    /** A row of the mage tab. A {@code max} of -1 is the stat's own maximum: capacity, or full stamina or mind. */
    private Control mage(int y, boolean log, double min, double max, DoubleSupplier current, String stat) {
        Control control = new Control(left + PAD + 80, y, 214, 70, log, min, max, current, "set", stat);
        controls.add(control);
        return control;
    }

    private static String affinityTooltip(MagicElement element) {
        String name = StatCollector.translateToLocal(element.getTranslationKey());
        return String.format(
            Locale.ROOT,
            "%1$s affinity multiplies your outflux for %1$s spells, divides their misfire chance, and multiplies the %1$s pressure you take in. Drawing %1$s mana practises it.",
            name);
    }

    private static List<MagicElement> playable() {
        List<MagicElement> elements = new ArrayList<>();
        for (MagicElement element : MagicElement.values()) if (element.playable()) elements.add(element);
        return elements;
    }

    private MagicStats stats() {
        return MagicStats.getOrCreate(mc.thePlayer);
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        for (Control control : controls) {
            if (control.field.isFocused()) control.typed();
            control.flush();
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        // A paused integrated server would hold every edit back
        return false;
    }

    @Override
    public void updateScreen() {
        ticks++;
        for (Control control : controls) {
            control.field.updateCursorCounter();
            if (!control.field.isFocused()) control.field.setText(format(control.shown()));
            if (ticks % DRAG_SEND_INTERVAL == 0) control.flush();
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == DONE) mc.displayGuiScreen(null);
        else if (button.id == TAB_MAGE || button.id == TAB_ELEMENTS || button.id == TAB_KNOBS) {
            for (Control control : controls) control.flush();
            tab = button.id;
            initGui();
        } else if (button.id == NEUTRAL) for (MagicElement element : playable()) {
            UralteZauberNetwork.sendMagicCommand("set", "affinity", element.getSerializedName(), "1");
        }
        else if (button.id == KNOBS_AT_1) for (MagicKnob knob : MagicKnob.values()) {
            UralteZauberNetwork.sendMagicCommand("knob", knob.getSerializedName(), "1");
        }
        else if (button.id >= PRESETS && button.id < PRESETS + PRESET_DAYS.length)
            UralteZauberNetwork.sendMagicCommand("preset", argument(PRESET_DAYS[button.id - PRESETS]));
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        // Clicking away from a field keeps what was typed in it, as Enter does
        for (Control control : controls) if (control.field.isFocused() && !control.inField(mouseX, mouseY)) {
            control.typed();
            control.field.setFocused(false);
        }
        if (menuFor != null) {
            // The menu takes the click: its one item resets the row, anywhere else closes it
            if (button == 0 && overMenu(mouseX, mouseY)) {
                menuFor.flush();
                menuFor.reset();
            }
            menuFor = null;
            return;
        }
        if (button == 1) {
            Control row = rowAt(mouseX, mouseY);
            if (row != null) {
                menuFor = row;
                menuX = mouseX;
                menuY = mouseY;
                return;
            }
        }
        super.mouseClicked(mouseX, mouseY, button);
        for (Control control : controls) control.field.mouseClicked(mouseX, mouseY, button);
    }

    /** The row under the mouse, from its label to the end of its slider, or null. */
    private Control rowAt(int mouseX, int mouseY) {
        for (Control control : controls) {
            Slider slider = control.slider;
            if (mouseX >= left + PAD && mouseX < slider.xPosition + slider.width
                && mouseY >= slider.yPosition - 2
                && mouseY < slider.yPosition + slider.height + 2) return control;
        }
        return null;
    }

    private String menuLabel() {
        return "Reset to " + format(menuFor.resetValue());
    }

    private boolean overMenu(int mouseX, int mouseY) {
        int width = fontRendererObj.getStringWidth(menuLabel()) + 12;
        return mouseX >= menuX && mouseX < menuX + width && mouseY >= menuY && mouseY < menuY + 14;
    }

    @Override
    protected void keyTyped(char character, int key) {
        if (menuFor != null && key == Keyboard.KEY_ESCAPE) {
            menuFor = null;
            return;
        }
        for (Control control : controls) {
            if (!control.field.isFocused()) continue;
            if (key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER) {
                control.typed();
                control.field.setFocused(false);
            } else if (key == Keyboard.KEY_ESCAPE) control.field.setFocused(false);
            else control.field.textboxKeyTyped(character, key);
            return;
        }
        super.keyTyped(character, key);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawRect(left - 1, top - 1, left + PANEL_WIDTH + 1, top + panelHeight + 1, EDGE);
        drawRect(left, top, left + PANEL_WIDTH, top + panelHeight, PANEL);
        fontRendererObj.drawStringWithShadow("Magic stats", left + PAD, top + 10, TEXT);
        fontRendererObj
            .drawString("debug", left + PAD + fontRendererObj.getStringWidth("Magic stats") + 6, top + 10, MUTED);
        if (tab == TAB_MAGE) fontRendererObj.drawString("Preset", left + PAD, top + 33, MUTED);
        drawRect(left + PAD, top + BODY - 8, left + PANEL_WIDTH - PAD, top + BODY - 7, EDGE);

        if (tab == TAB_KNOBS) {
            fontRendererObj.drawString(
                "each multiplies a whole family of numbers, for every mage",
                left + PAD,
                top + BODY - 28,
                MUTED);
            fontRendererObj.drawString("and is saved to the config at once", left + PAD, top + BODY - 18, MUTED);
        } else if (tab == TAB_ELEMENTS) {
            fontRendererObj.drawString(
                "affinity: widens the channel for the element, steadies it, draws its pressure",
                left + PAD,
                top + BODY - 18,
                MUTED);
        }
        for (Control control : controls)
            fontRendererObj.drawString(control.label, left + PAD, control.slider.yPosition + 2, TEXT);
        super.drawScreen(mouseX, mouseY, partialTicks);
        for (Control control : controls) control.field.drawTextBox();
        if (menuFor != null) {
            String label = menuLabel();
            int width = fontRendererObj.getStringWidth(label) + 12;
            drawRect(menuX - 1, menuY - 1, menuX + width + 1, menuY + 15, EDGE);
            drawRect(menuX, menuY, menuX + width, menuY + 14, overMenu(mouseX, mouseY) ? ACCENT : MENU);
            fontRendererObj.drawString(label, menuX + 6, menuY + 3, TEXT);
            return;
        }
        Control hovered = rowAt(mouseX, mouseY);
        if (hovered != null && !hovered.slider.dragging) {
            List<String> lines = new ArrayList<>();
            for (Object line : fontRendererObj.listFormattedStringToWidth(hovered.tooltip.get(), TOOLTIP_WIDTH))
                lines.add((String) line);
            lines.add("\u00a78Right click to reset");
            drawHoveringText(lines, mouseX, mouseY, fontRendererObj);
        }
    }

    /** The most a stat whose range has no fixed top can be: the reserve's capacity, full stamina or mind. */
    private double ceiling(String stat) {
        return switch (stat) {
            case "reserve" -> stats().getCapacity();
            case "stamina" -> stats().getMaxStamina();
            default -> stats().getMaxComposure();
        };
    }

    /** Short, as the stats read: whole numbers from 100 up, more places below. */
    static String format(double value) {
        double size = Math.abs(value);
        String pattern = size >= 100 ? "%.0f" : size >= 10 ? "%.1f" : size >= 1 ? "%.2f" : "%.3f";
        String text = String.format(Locale.ROOT, pattern, value);
        return text.contains(".") ? text.replaceAll("0+$", "")
            .replaceAll("\\.$", "") : text;
    }

    /** A value as a command argument, without exponent or trailing zeros. */
    static String argument(double value) {
        return BigDecimal.valueOf(value)
            .round(MathContext.DECIMAL64)
            .stripTrailingZeros()
            .toPlainString();
    }

    /**
     * Rounds a slid value to two significant figures on a log scale, or to a whole number on a linear one.
     */
    static double snap(double value, boolean log, double span) {
        if (!log) return Math.rint(value);
        if (value <= 0) return value;
        return new BigDecimal(value).round(new MathContext(2))
            .doubleValue();
    }

    /** One stat or knob: its slider, its field, and the command that sets it, to which the value is added. */
    private final class Control {

        private final boolean log;
        private final DoubleSupplier min, max, current;
        private final String[] command;
        private final Slider slider;
        private final GuiTextField field;
        private String label = "";
        private java.util.function.Supplier<String> tooltip = () -> "";
        private DoubleSupplier reset;
        private double pending = Double.NaN, sent = Double.NaN;
        private int sentAt = -SENT_SHOWN;

        private Control(int x, int y, int sliderWidth, int fieldWidth, boolean log, double min, double max,
            DoubleSupplier current, String... command) {
            this.log = log;
            this.min = () -> min;
            this.max = max >= 0 ? () -> max : () -> ceiling(command[1]);
            this.current = current;
            this.command = command;
            slider = new Slider(this, x, y, sliderWidth);
            field = new GuiTextField(fontRendererObj, x + sliderWidth + 6, y, fieldWidth, FIELD_HEIGHT);
            field.setMaxStringLength(16);
            field.setText(format(current.getAsDouble()));
        }

        /** Its label, what hovering it explains, and the value a reset sets. */
        Control described(String label, java.util.function.Supplier<String> tooltip, DoubleSupplier reset) {
            this.label = label;
            this.tooltip = tooltip;
            this.reset = reset;
            return this;
        }

        double resetValue() {
            return reset == null ? current.getAsDouble() : reset.getAsDouble();
        }

        void reset() {
            pending = Double.NaN;
            send(resetValue());
        }

        double position(double value) {
            double low = min.getAsDouble(), high = Math.max(low + 1.0E-9, max.getAsDouble());
            double p = log ? Math.log(Math.max(value, low) / low) / Math.log(high / low) : (value - low) / (high - low);
            return Math.max(0, Math.min(1, p));
        }

        double valueAt(double position) {
            double low = min.getAsDouble(), high = Math.max(low + 1.0E-9, max.getAsDouble());
            double value = log ? low * Math.pow(high / low, position) : low + (high - low) * position;
            return snap(value, log, high - low);
        }

        void slide(double value) {
            pending = value;
        }

        /** What to show: the value being slid or just sent, until the server's copy has caught up. */
        double shown() {
            if (!Double.isNaN(pending)) return pending;
            return ticks - sentAt < SENT_SHOWN ? sent : current.getAsDouble();
        }

        /** Sends the slid value, if it is new. */
        void flush() {
            if (Double.isNaN(pending) || pending == sent) return;
            send(pending);
            pending = Double.NaN;
        }

        /** Sends what was typed, if it is a number and not what the field already showed. */
        void typed() {
            String text = field.getText()
                .trim()
                .replace(',', '.');
            if (text.equals(format(shown()))) return;
            try {
                send(Double.parseDouble(text));
            } catch (NumberFormatException e) {
                field.setText(format(current.getAsDouble()));
            }
        }

        boolean inField(int mouseX, int mouseY) {
            return mouseX >= field.xPosition && mouseX < field.xPosition + field.getWidth()
                && mouseY >= field.yPosition
                && mouseY < field.yPosition + FIELD_HEIGHT;
        }

        private void send(double value) {
            sent = value;
            sentAt = ticks;
            String[] arguments = new String[command.length + 1];
            System.arraycopy(command, 0, arguments, 0, command.length);
            arguments[command.length] = argument(value);
            UralteZauberNetwork.sendMagicCommand(arguments);
        }
    }

    /** A flat slider, filled to its value, with the value written across it. */
    private final class Slider extends GuiButton {

        private final Control control;
        private boolean dragging;
        private double draggedTo;

        private Slider(Control control, int x, int y, int width) {
            super(-1, x, y, width, 12, "");
            this.control = control;
        }

        private double positionAt(int mouseX) {
            return Math.max(0, Math.min(1, (mouseX - xPosition) / (double) width));
        }

        @Override
        public void drawButton(Minecraft minecraft, int mouseX, int mouseY) {
            if (!visible) return;
            if (dragging) {
                draggedTo = control.valueAt(positionAt(mouseX));
                control.slide(draggedTo);
            }
            double value = dragging ? draggedTo : control.shown();
            int filled = xPosition + (int) Math.round(control.position(value) * width);
            boolean hovered = mouseX >= xPosition && mouseY >= yPosition
                && mouseX < xPosition + width
                && mouseY < yPosition + height;
            drawRect(xPosition, yPosition, xPosition + width, yPosition + height, TRACK);
            drawRect(xPosition, yPosition, filled, yPosition + height, hovered || dragging ? 0xFFA08CF0 : ACCENT);
            int knob = Math.max(xPosition, Math.min(xPosition + width - 2, filled - 1));
            drawRect(knob, yPosition - 1, knob + 2, yPosition + height + 1, KNOB);
            drawCenteredString(minecraft.fontRenderer, format(value), xPosition + width / 2, yPosition + 2, TEXT);
        }

        @Override
        public boolean mousePressed(Minecraft minecraft, int mouseX, int mouseY) {
            if (!enabled || !visible
                || mouseX < xPosition
                || mouseY < yPosition
                || mouseX >= xPosition + width
                || mouseY >= yPosition + height) return false;
            dragging = true;
            draggedTo = control.valueAt(positionAt(mouseX));
            control.slide(draggedTo);
            return true;
        }

        @Override
        public void mouseReleased(int mouseX, int mouseY) {
            if (!dragging) return;
            dragging = false;
            control.slide(control.valueAt(positionAt(mouseX)));
            control.flush();
        }

        @Override
        public void func_146113_a(SoundHandler sounds) {
            // Sliders slide without a click
        }
    }

    /** A flat button: lit when hovered, or when it stands for what is shown or set now. */
    private final class Flat extends GuiButton {

        private Flat(int id, int x, int y, int width, String label) {
            super(id, x, y, width, 14, label);
        }

        private boolean active() {
            if (id == TAB_MAGE || id == TAB_ELEMENTS || id == TAB_KNOBS) return id == tab;
            if (id >= PRESETS && id < PRESETS + PRESET_DAYS.length)
                return stats().isPractised(PRESET_DAYS[id - PRESETS]);
            return false;
        }

        @Override
        public void drawButton(Minecraft minecraft, int mouseX, int mouseY) {
            if (!visible) return;
            boolean hovered = mouseX >= xPosition && mouseY >= yPosition
                && mouseX < xPosition + width
                && mouseY < yPosition + height;
            boolean active = active();
            drawRect(xPosition, yPosition, xPosition + width, yPosition + height, active ? ACCENT : EDGE);
            if (hovered) drawRect(xPosition, yPosition, xPosition + width, yPosition + height, 0x30FFFFFF);
            drawCenteredString(
                minecraft.fontRenderer,
                displayString,
                xPosition + width / 2,
                yPosition + 3,
                active || hovered ? TEXT : MUTED);
        }
    }
}
