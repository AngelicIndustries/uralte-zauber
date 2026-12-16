package industries.angelic.uraltezauber.compat.dashboard;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.gui.ScaledResolution;

import com.gtnewhorizons.dashboard.api.HudBounds;
import com.gtnewhorizons.dashboard.api.HudElement;
import com.gtnewhorizons.dashboard.api.HudRegistry;
import com.gtnewhorizons.dashboard.api.HudShift;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.client.gui.HudSlots;

/**
 * The HUD's pieces as elements of Dashboard's HUD editor, to move, resize or hide there. The only class using
 * Dashboard's API, so it is only loaded with Dashboard installed ({@link HudSlots#DASHBOARD}).
 */
@SideOnly(Side.CLIENT)
public final class DashboardHud {

    private static final Map<HudSlots.Slot, HudElement> ELEMENTS = new IdentityHashMap<>();
    private static final HudShift VANILLA = new HudShift();

    public static void register(List<HudSlots.Slot> slots) {
        for (HudSlots.Slot slot : slots) {
            HudElement element = new HudElement(
                UralteZauber.MODID + ":" + slot.id(),
                (screenWidth, screenHeight) -> bounds(slot.defaultBounds(screenWidth, screenHeight)));
            element.setActiveCheck(slot::isActive);
            if (slot.sample() != null) element.setPreview(
                (screenWidth, screenHeight) -> HudRegistry.render(
                    element,
                    () -> slot.sample()
                        .draw(slot.defaultBounds(screenWidth, screenHeight), screenWidth, screenHeight)));
            HudRegistry.register(element);
            ELEMENTS.put(slot, element);
        }
    }

    /** False when the player hid the piece, so it isn't drawn. */
    public static boolean begin(HudSlots.Slot slot, ScaledResolution resolution) {
        HudElement element = ELEMENTS.get(slot);
        return element == null || HudRegistry.beginRender(element, resolution);
    }

    public static void end() {
        HudRegistry.endRender();
    }

    /** Where a point drawn at x, y in the piece's default place shows, where the player put it, and its scale. */
    public static float[] toScreen(HudSlots.Slot slot, int x, int y) {
        HudElement element = ELEMENTS.get(slot);
        if (element == null) return new float[] { x, y, 1 };
        ScaledResolution resolution = HudRegistry.getResolution();
        int[] from = slot.defaultBounds(resolution.getScaledWidth(), resolution.getScaledHeight());
        HudBounds to = HudRegistry.getBounds(element);
        float scale = from[2] > 0 ? (float) to.width / from[2] : 1;
        return new float[] { to.x + (x - from[0]) * scale, to.y + (y - from[1]) * scale, scale };
    }

    /** Moves what is drawn next as Dashboard moves one of its own elements; false when the player hid it. */
    public static boolean beginVanilla(String id, ScaledResolution resolution) {
        HudElement element = HudRegistry.getElement(id);
        return element == null || VANILLA.begin(element, resolution);
    }

    public static void endVanilla() {
        VANILLA.end();
    }

    private static HudBounds bounds(int[] bounds) {
        return new HudBounds(bounds[0], bounds[1], bounds[2], bounds[3]);
    }

    private DashboardHud() {}
}
