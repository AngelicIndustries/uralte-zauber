package industries.angelic.uraltezauber.client.render;

import java.util.IdentityHashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.item.ItemStack;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import industries.angelic.uraltezauber.client.gui.GuiArcaneJournal;
import industries.angelic.uraltezauber.client.gui.GuiSpellBook;
import industries.angelic.uraltezauber.common.item.ItemArcaneJournal;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.tile.TileEntityLectern;

/**
 * Angelica's antialiased font uses its own shader, bypassing the world's temporal jitter and material buffers.
 * Print nearby spreads between world passes so the shader pack sees one opaque texture on each moving leaf.
 */
public final class LecternPages {

    private static final int WIDTH = 288, HEIGHT = 180;
    private final Map<TileEntityLectern, Spread> visible = new IdentityHashMap<>();
    private final GuiArcaneJournal journal = new GuiArcaneJournal();
    private ItemStack lastSpell;
    private GuiSpellBook spell;

    private static final class Spread {

        Framebuffer paper;
        ItemStack stack;
        int page;
        long printed;
        boolean requested;
    }

    Framebuffer request(TileEntityLectern tile) {
        Spread spread = visible.computeIfAbsent(tile, ignored -> new Spread());
        spread.requested = true;
        return spread.paper;
    }

    @SubscribeEvent
    public void prepare(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START || visible.isEmpty()) return;
        Minecraft mc = Minecraft.getMinecraft();
        int previous = -1;
        try {
            var it = visible.entrySet()
                .iterator();
            while (it.hasNext()) {
                var entry = it.next();
                TileEntityLectern tile = entry.getKey();
                Spread spread = entry.getValue();
                boolean discard = !spread.requested || tile.isInvalid()
                    || tile.getWorldObj() != mc.theWorld
                    || mc.thePlayer == null
                    || !tile.hasBook();
                spread.requested = false;
                long now = discard ? 0 : mc.theWorld.getTotalWorldTime();
                ItemStack stack = discard ? null : tile.getStack();
                // Reprint on a page turn, and periodically for live stats and newly learned spells.
                if (!discard && spread.paper != null
                    && spread.page == tile.page()
                    && ItemStack.areItemStacksEqual(stack, spread.stack)
                    && now - spread.printed < (tile.hasJournal() ? 4 : 20)) continue;
                // Both creation and deletion bind framebuffers. Leave GL alone on cache hits.
                if (previous == -1) {
                    previous = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
                    GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
                    OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
                }
                if (discard) {
                    if (spread.paper != null) spread.paper.deleteFramebuffer();
                    it.remove();
                    continue;
                }
                print(tile, spread);
                spread.printed = now;
                spread.stack = stack;
                spread.page = tile.page();
            }
        } finally {
            if (previous != -1) {
                OpenGlHelper.func_153171_g(OpenGlHelper.field_153198_e, previous);
                GL11.glPopAttrib();
            }
        }
    }

    private void print(TileEntityLectern tile, Spread spread) {
        if (spread.paper == null) {
            spread.paper = new Framebuffer(WIDTH * 2, HEIGHT * 2, false);
            spread.paper.setFramebufferFilter(GL11.GL_LINEAR);
        }
        spread.paper.bindFramebuffer(true);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        GL11.glColorMask(true, true, true, true);
        GL11.glClearColor(1, 239 / 255F, 202 / 255F, 1);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
        GL11.glColorMask(true, true, true, false);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_FOG);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glAlphaFunc(GL11.GL_GREATER, .1F);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();
        GL11.glOrtho(0, WIDTH, HEIGHT, 0, -100, 100);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPushMatrix();
        try {
            GL11.glLoadIdentity();
            GL11.glColor4f(1, 1, 1, 1);
            printLeaf(tile, false, true);
            GL11.glTranslatef(WIDTH / 2, 0, 0);
            GL11.glColor4f(1, 1, 1, 1);
            printLeaf(tile, true, true);
        } finally {
            GL11.glPopMatrix();
            GL11.glMatrixMode(GL11.GL_PROJECTION);
            GL11.glPopMatrix();
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
        }
    }

    void printLeaf(TileEntityLectern tile, boolean right, boolean detail) {
        boolean diary = tile.hasJournal();
        var selected = tile.journalSpell(Minecraft.getMinecraft().thePlayer);
        boolean magic = tile.hasSpell() || selected != null;
        if (magic) {
            ItemStack book = diary ? ModItems.SPELL_BOOK.createStack(selected) : tile.getStack();
            if (!ItemStack.areItemStacksEqual(lastSpell, book)) {
                lastSpell = book;
                spell = new GuiSpellBook(book);
            }
            spell.printLeaf(right, detail);
        } else if (detail && diary) journal.printLeaf(right, ItemArcaneJournal.tab(tile.getStack()));
        else if (detail) vanillaPage(tile, right);
    }

    private static void vanillaPage(TileEntityLectern tile, boolean right) {
        ItemStack book = tile.getStack();
        if (!book.hasTagCompound()) return;
        int x = right ? 10 : 18;
        int index = tile.page() + (right ? 1 : 0);
        String page = book.getTagCompound()
            .getTagList("pages", 8)
            .getStringTagAt(index);
        Minecraft.getMinecraft().fontRenderer.drawSplitString(page, x, 19, 116, 0x38271C);
    }

    static void drawLeaf(Framebuffer paper, boolean right) {
        paper.bindFramebufferTexture();
        int x = right ? 0 : 8;
        float u = (right ? .5F : 0) + (float) x / WIDTH;
        float end = u + 136F / WIDTH;
        float edge = 8F / HEIGHT;
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setNormal(0, 0, 1);
        t.addVertexWithUV(x, 172, 0, u, edge);
        t.addVertexWithUV(x + 136, 172, 0, end, edge);
        t.addVertexWithUV(x + 136, 8, 0, end, 1 - edge);
        t.addVertexWithUV(x, 8, 0, u, 1 - edge);
        t.draw();
    }
}
