package industries.angelic.uraltezauber.client.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.client.render.SpellColours;
import industries.angelic.uraltezauber.common.magic.SustainedCasts;

/**
 * The spells the player keeps standing, above their reserve: each one's icon, rimmed in its colour, and what it costs a
 * second.
 */
@SideOnly(Side.CLIENT)
public final class SustainedIndicator {

    private static final int ICON = 9, NUMBER_GAP = 2, ENTRY_GAP = 4;
    private static final float NUMBER_SCALE = 0.75F;

    private static List<SustainedCasts.Entry> entries = new ArrayList<>();

    public static void set(List<SustainedCasts.Entry> received) {
        entries = new ArrayList<>(received);
    }

    public static boolean any() {
        return !entries.isEmpty();
    }

    /** Every cast the player keeps standing. */
    public static List<SustainedCasts.Entry> entries() {
        return entries;
    }

    /** The player's cast of this spell, if they keep one standing. */
    public static SustainedCasts.Entry entry(ResourceLocation spell) {
        if (spell != null) for (SustainedCasts.Entry entry : entries) if (entry.spell.equals(spell)) return entry;
        return null;
    }

    /** Draws the row with its left edge at {@code x} and its top at {@code y}. */
    static void draw(Minecraft minecraft, int x, int y, float alpha) {
        int at = x;
        for (SustainedCasts.Entry entry : entries) {
            int rgb = SpellColours.rgb(entry.spell);
            int rim = (Math.round(alpha * 255) << 24) | rgb;
            Gui.drawRect(at - 1, y - 1, at + ICON + 1, y + ICON + 1, rim);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glColor4f(1, 1, 1, alpha);
            minecraft.getTextureManager()
                .bindTexture(icon(entry.spell));
            Gui.func_152125_a(at, y, 0, 0, 32, 32, ICON, ICON, 32, 32);
            String number = upkeep(entry.upkeep);
            GL11.glPushMatrix();
            GL11.glTranslatef(at + ICON + NUMBER_GAP, y + (ICON - 8 * NUMBER_SCALE) / 2 + 0.5F, 0);
            GL11.glScalef(NUMBER_SCALE, NUMBER_SCALE, 1);
            minecraft.fontRenderer
                .drawStringWithShadow(number, 0, 0, (Math.max(4, Math.round(alpha * 255)) << 24) | 0xEBEBEB);
            GL11.glPopMatrix();
            at += ICON + NUMBER_GAP
                + Math.round(minecraft.fontRenderer.getStringWidth(number) * NUMBER_SCALE)
                + ENTRY_GAP;
        }
        GL11.glColor4f(1, 1, 1, 1);
    }

    /** A second's upkeep as the row reads it: tenths below ten, whole numbers above. */
    static String upkeep(double upkeep) {
        return String.format(Locale.ROOT, upkeep < 10 ? "%.1f" : "%.0f", upkeep);
    }

    private static ResourceLocation icon(ResourceLocation spell) {
        return new ResourceLocation(spell.getResourceDomain(), "textures/spells/" + spell.getResourcePath() + ".png");
    }

    private SustainedIndicator() {}
}
