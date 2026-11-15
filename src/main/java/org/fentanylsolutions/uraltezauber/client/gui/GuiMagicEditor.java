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
import org.fentanylsolutions.uraltezauber.common.magic.MagicStage;
import org.fentanylsolutions.uraltezauber.common.magic.MagicStats;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.lwjgl.input.Keyboard;

/**
 * {@code /uzmagic gui}: every one of the player's magic stats on a slider, with a field for an exact value and presets
 * for each stage of a mage, and the big knobs that scale every mage's. Edits go to the server as {@code /uzmagic} would
 * send them, so they need the same rights. The game runs on behind it, so the bars show each change as it lands.
 */
public final class GuiMagicEditor extends GuiScreen {

    private static final int PANEL_WIDTH = 392, ROW = 18, BODY = 58, PAD = 10;
    private static final int TAB_MAGE = 1, TAB_ELEMENTS = 2, TAB_KNOBS = 3, DONE = 4, NEUTRAL = 5, KNOBS_AT_1 = 6,
        PRESETS = 10;
    private static final int PANEL = 0xE4101219, EDGE = 0xFF2E3344, TEXT = 0xFFE6E8EE, MUTED = 0xFF969CAE;
    private static final int ACCENT = 0xFF8D76E4, TRACK = 0xFF232733, KNOB = 0xFFF2F2F8;
    /** Ticks between edits sent while a slider is dragged. */
    private static final int DRAG_SEND_INTERVAL = 3;
    /** Ticks a value sent is shown before the server's copy, which follows within a few, is trusted again. */
    private static final int SENT_SHOWN = 12;

    /** Which tab was open, kept for the next time the editor opens. */
    private static int tab = TAB_MAGE;

    private final List<Control> controls = new ArrayList<>();
    private int left, top, panelHeight, ticks;

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        buttonList.clear();
        controls.clear();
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
        if (tab == TAB_MAGE) for (MagicStage stage : MagicStage.values()) {
            String name = stage.getSerializedName();
            buttonList.add(
                new Flat(
                    PRESETS + stage.ordinal(),
                    presetX,
                    top + 30,
                    74,
                    Character.toUpperCase(name.charAt(0)) + name.substring(1)));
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
                        name));
                y += ROW;
            }
        } else if (tab == TAB_KNOBS) {
            buttonList.add(new Flat(KNOBS_AT_1, left + PAD, top + panelHeight - 22, 100, "All at 1"));
            for (MagicKnob knob : MagicKnob.values()) {
                controls.add(
                    new Control(
                        left + PAD + 80,
                        y,
                        214,
                        70,
                        true,
                        0.1,
                        10,
                        knob::get,
                        "knob",
                        knob.getSerializedName()));
                y += ROW;
            }
        } else {
            mage(y, true, 10, 10000, () -> stats().getCapacity(), "capacity");
            mage(y += ROW, false, 0, -1, () -> stats().getReserve(), "reserve");
            mage(y += ROW, true, 0.5, 1000, () -> stats().getOutflux(), "outflux");
            mage(y += ROW, true, 0.005, 30, () -> stats().getInflux(), "influx");
            mage(y += ROW, false, 0, -1, () -> stats().getStamina(), "stamina");
            mage(y += ROW, false, 0, -1, () -> stats().getComposure(), "composure");
        }
        for (Control control : controls) buttonList.add(control.slider);
    }

    /** A row of the mage tab. A {@code max} of -1 is the stat's own maximum: capacity, or full stamina or mind. */
    private void mage(int y, boolean log, double min, double max, DoubleSupplier current, String stat) {
        controls.add(new Control(left + PAD + 80, y, 214, 70, log, min, max, current, "set", stat));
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
        for (Control control : controls) control.flush();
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
        else if (button.id >= PRESETS && button.id < PRESETS + MagicStage.values().length) UralteZauberNetwork
            .sendMagicCommand("preset", MagicStage.values()[button.id - PRESETS].getSerializedName());
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        super.mouseClicked(mouseX, mouseY, button);
        for (Control control : controls) control.field.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void keyTyped(char character, int key) {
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
            int y = top + BODY;
            for (MagicKnob knob : MagicKnob.values()) {
                fontRendererObj.drawString(
                    StatCollector.translateToLocal(knob.getTranslationKey()) + " ×",
                    left + PAD,
                    y + 2,
                    TEXT);
                y += ROW;
            }
        } else if (tab == TAB_ELEMENTS) {
            fontRendererObj.drawString(
                "affinity: widens the channel for the element, steadies it, draws its pressure",
                left + PAD,
                top + BODY - 18,
                MUTED);
            int y = top + BODY;
            for (MagicElement element : playable()) {
                fontRendererObj
                    .drawString(StatCollector.translateToLocal(element.getTranslationKey()), left + PAD, y + 2, TEXT);
                y += ROW;
            }
        } else {
            String[] labels = { "Capacity", "Reserve", "Outflux /t", "Influx /t", "Stamina", "Composure" };
            for (int i = 0; i < labels.length; i++)
                fontRendererObj.drawString(labels[i], left + PAD, top + BODY + i * ROW + 2, TEXT);

        }
        // The other tabs keep a button there
        if (tab == TAB_MAGE) fontRendererObj
            .drawString("Drag a slider, or type a value and press Enter", left + PAD, top + panelHeight - 18, MUTED);
        super.drawScreen(mouseX, mouseY, partialTicks);
        for (Control control : controls) control.field.drawTextBox();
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
            field = new GuiTextField(fontRendererObj, x + sliderWidth + 6, y, fieldWidth, 12);
            field.setMaxStringLength(16);
            field.setText(format(current.getAsDouble()));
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

        void typed() {
            try {
                send(
                    Double.parseDouble(
                        field.getText()
                            .trim()
                            .replace(',', '.')));
            } catch (NumberFormatException e) {
                field.setText(format(current.getAsDouble()));
            }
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
            if (id >= PRESETS && id < PRESETS + MagicStage.values().length)
                return MagicStage.values()[id - PRESETS].matches(stats());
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
