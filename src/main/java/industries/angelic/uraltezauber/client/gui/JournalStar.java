package industries.angelic.uraltezauber.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;

import org.lwjgl.opengl.GL11;

import industries.angelic.uraltezauber.common.player.PlayerSpellData;

/** The same small glint leads from the journal to its ribbon and then to the unread line. */
public final class JournalStar {

    private JournalStar() {}

    public static boolean unread() {
        var player = Minecraft.getMinecraft().thePlayer;
        PlayerSpellData data = player == null ? null : PlayerSpellData.get(player);
        return data != null && data.hasUnreadGuide();
    }

    public static void draw(int x, int y) {
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_COLOR_BUFFER_BIT);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        int edge = 0xFF915209;
        int gold = Minecraft.getSystemTime() % 2000 < 220 ? 0xFFFFF88C : 0xFFFFCE21;
        Gui.drawRect(x - 1, y - 3, x + 2, y + 4, edge);
        Gui.drawRect(x - 3, y - 1, x + 4, y + 2, edge);
        Gui.drawRect(x - 2, y - 2, x + 3, y + 3, edge);
        Gui.drawRect(x - 1, y - 1, x + 2, y + 2, gold);
        Gui.drawRect(x, y - 3, x + 1, y + 4, gold);
        Gui.drawRect(x - 3, y, x + 4, y + 1, gold);
        Gui.drawRect(x, y, x + 1, y + 1, 0xFFFFFFDB);
        GL11.glPopAttrib();
    }
}
