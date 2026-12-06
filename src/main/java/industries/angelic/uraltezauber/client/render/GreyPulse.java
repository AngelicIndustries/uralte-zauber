package industries.angelic.uraltezauber.client.render;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Draws partly grey, for a spell a sneaking click would let go. Between {@link #begin} and {@link #end}, every texture
 * bound is its grey copy, the tessellator's colours turn toward their grey and more see-through, and {@link #color}
 * does the same for the GL colour that models use; the fading rides on the colours alone, so a textured part fades
 * once. It
 * changes only what is drawn, never how, so it holds under a shader pack too.
 */
@SideOnly(Side.CLIENT)
public final class GreyPulse {

    /** How much more see-through what turns fully grey is drawn, so that a bright spell's grey shows too. */
    public static final float FADE = 0.5F;

    private static volatile float amount, fading = FADE;
    private static volatile Thread thread;

    /** Draws grey by {@code value}, from 0 to 1, until {@link #end()}. */
    public static void begin(float value) {
        begin(value, FADE);
    }

    /**
     * As {@link #begin(float)}, as much more see-through at full grey as {@code strength}: higher for what is dim
     * already, such as a cloud, whose grey shows little.
     */
    public static void begin(float value, float strength) {
        thread = Thread.currentThread();
        fading = Math.max(0, Math.min(1, strength));
        amount = Math.max(0, Math.min(1, value));
    }

    public static void end() {
        amount = 0;
    }

    /** How grey what is drawn on this thread turns; 0 outside a grey pulse, and always for chunk builders. */
    public static float amount() {
        float value = amount;
        return value > 0 && Thread.currentThread() == thread ? value : 0;
    }

    /** The grey of a colour whose channels run from 0 to 255. */
    public static int grey(int red, int green, int blue) {
        float r = Math.max(0, Math.min(255, red)), g = Math.max(0, Math.min(255, green)),
            b = Math.max(0, Math.min(255, blue));
        return Math.min(255, Math.round(0.299F * r + 0.587F * g + 0.114F * b));
    }

    /** A colour channel, from 0 to 255, turned toward {@code grey} by {@code value}. */
    public static int shade(int channel, int grey, float value) {
        int clamped = Math.max(0, Math.min(255, channel));
        return Math.round(clamped + (grey - clamped) * value);
    }

    /** An opacity, from 0 to 255, made as much more see-through as {@code value} turns it grey. */
    public static int fade(int alpha, float value) {
        return Math.round(Math.max(0, Math.min(255, alpha)) * (1 - fading * value));
    }

    /** Sets the GL colour, turned toward its grey by the amount in force. */
    public static void color(float red, float green, float blue, float alpha) {
        float value = amount();
        if (value <= 0) {
            GL11.glColor4f(red, green, blue, alpha);
            return;
        }
        float grey = 0.299F * red + 0.587F * green + 0.114F * blue;
        GL11.glColor4f(
            red + (grey - red) * value,
            green + (grey - green) * value,
            blue + (grey - blue) * value,
            alpha * (1 - fading * value));
    }

    private GreyPulse() {}
}
