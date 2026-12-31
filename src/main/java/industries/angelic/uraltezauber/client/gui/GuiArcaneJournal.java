package industries.angelic.uraltezauber.client.gui;

import static industries.angelic.uraltezauber.common.gui.JournalContainer.GUIDE;
import static industries.angelic.uraltezauber.common.gui.JournalContainer.LOG;
import static industries.angelic.uraltezauber.common.gui.JournalContainer.SPELLS;
import static industries.angelic.uraltezauber.common.gui.JournalContainer.STATS;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

import com.github.bsideup.jabel.Desugar;

import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.common.block.ModBlocks;
import industries.angelic.uraltezauber.common.gui.JournalContainer;
import industries.angelic.uraltezauber.common.item.ItemArcaneJournal;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.magic.MagicElement;
import industries.angelic.uraltezauber.common.magic.MagicStats;
import industries.angelic.uraltezauber.common.player.GuideEntry;
import industries.angelic.uraltezauber.common.player.PlayerSpellData;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.common.spell.SpellTranslations;
import industries.angelic.uraltezauber.common.wand.WandParts;
import industries.angelic.uraltezauber.config.ClientConfig;

/** Each spread uses the writing half of a novice spellbook on both sides. */
public final class GuiArcaneJournal extends GuiScreen {

    private static final ResourceLocation PAPER = new ResourceLocation(
        "uraltezauber:textures/gui/spell_book_novice.png");
    private static final int INK = 0x38271C, RED = 0x883925, FADED = 0x74573F;
    private final JournalContainer reading;
    private GuiSpellBook preview;
    private boolean opened;

    public GuiArcaneJournal(JournalContainer reading) {
        this.reading = reading;
    }

    /** Renderer for a journal lying open in the world. */
    public GuiArcaneJournal() {
        this(null);
    }

    private static final String[] TABS = { "stats", "log", "spells", "guide" };
    private static final int[] CLOTH = { 0xFFAD4840, 0xFF478377, 0xFF79619F, 0xFF47618C };
    private final ItemStack[] icons = { new ItemStack(ModItems.WIZARD_HAT), new ItemStack(Items.writable_book),
        new ItemStack(ModItems.NOVICE_WAND), new ItemStack(ModBlocks.LECTERN) };
    private static final int GUIDE_ROWS = 5;
    private final List<GuideEntry> guide = new ArrayList<>();
    private GuideEntry article, previousArticle;
    private final ItemStack wand = WandParts.starter(SpellElement.MAGIC)
        .fused();
    private final ItemStack apprenticeWand = new ItemStack(ModItems.APPRENTICE_WAND);
    private final ItemStack bench = new ItemStack(ModBlocks.ARCANE_WORKBENCH);
    private final ItemStack casting = ModItems.SPELL_BOOK.createStack(SpellIds.MAGIC_MISSILE);
    private final ItemStack crystal = new ItemStack(ModItems.MAGIC_CRYSTAL);
    private final ItemStack slab = new ItemStack(Blocks.wooden_slab);
    private final ItemStack[] wandRecipe = { null, null, crystal, null, new ItemStack(Items.stick), null,
        new ItemStack(Items.gold_nugget), null, null };
    private final ItemStack[] lecternRecipe = { slab, slab, slab, null, new ItemStack(Blocks.bookshelf), null, null,
        slab, null };
    private final List<Leaf> pages = new ArrayList<>();
    private final List<List<Day>> logPages = new ArrayList<>();
    private final int[] offsets = new int[TABS.length];
    private final float[] lengths = { 26, 21, 21, 21 };
    private int tab, left, top;
    private long lastFrame;
    private MagicElement filter;
    private GuiTextField search;
    private boolean searching;

    @Desugar
    private record Entry(ResourceLocation id, String name, ResourceLocation icon) {}

    @Desugar
    private record Leaf(MagicElement element, List<Entry> spells) {}

    @Desugar
    private record Day(long day, List<String> changes) {}

    @Override
    public void initGui() {
        left = (width - 314) / 2;
        top = (height - 180) / 2;
        String query = search == null ? "" : search.getText();
        search = new GuiTextField(fontRendererObj, left + 19, top + 20, 94, 12);
        search.setEnableBackgroundDrawing(false);
        search.setTextColor(INK);
        search.setText(query);
        search.setFocused(searching);
        search.setCanLoseFocus(false);
        lastFrame = System.nanoTime();
        PlayerSpellData data = PlayerSpellData.getOrCreate(mc.thePlayer);
        pagesFrom(data);
        guideFrom(data);
        logFrom(data);
        if (reading != null) {
            mc.thePlayer.openContainer = reading;
            if (!opened) {
                opened = true;
                tab = reading.tab();
                article = reading.guide(mc.thePlayer);
                ResourceLocation id = reading.preview(mc.thePlayer);
                if (id != null) {
                    preview = new GuiSpellBook(ModItems.SPELL_BOOK.createStack(id));
                    for (int i = 0; i < pages.size(); i++) {
                        if (pages.get(i).spells.stream()
                            .anyMatch(entry -> id.equals(entry.id))) {
                            offsets[SPELLS] = i - i % 2;
                            break;
                        }
                    }
                }
                for (int i = 0; i < lengths.length; i++) lengths[i] = i == tab ? 26 : 21;
            }
        }
    }

    private void logFrom(PlayerSpellData data) {
        logPages.clear();
        int remaining = 0;
        List<Day> page = null;
        NBTTagList log = data.growthLog();
        for (int i = log.tagCount() - 1; i >= 0; i--) {
            NBTTagCompound day = log.getCompoundTagAt(i);
            NBTTagList lines = day.getTagList("lines", 8);
            List<String> changes = new ArrayList<>();
            for (int line = 0; line < lines.tagCount(); line++) {
                changes.add(
                    IChatComponent.Serializer.func_150699_a(lines.getStringTagAt(line))
                        .getUnformattedText());
            }
            // Keep a whole day together. Two short days fit on one leaf.
            int height = 22 + 12 * changes.size();
            if (height > remaining || page == null || page.size() == 2) {
                page = new ArrayList<>();
                logPages.add(page);
                remaining = 116;
            }
            page.add(new Day(day.getLong("day"), changes));
            remaining -= height;
        }
    }

    private void pagesFrom(PlayerSpellData data) {
        pages.clear();
        String query = tab != SPELLS || search == null ? ""
            : search.getText()
                .trim()
                .toLowerCase(Locale.ROOT);
        for (MagicElement element : MagicElement.values()) {
            if (filter != null && element != filter) continue;
            List<Entry> entries = new ArrayList<>();
            for (ResourceLocation id : data.getJournalSpells()) {
                var spell = SpellDataManager.current()
                    .get(id);
                if (spell == null || MagicElement.of(spell.getElement()) != element) continue;
                String name = SpellTranslations.displayName(id);
                if (!name.toLowerCase(Locale.ROOT)
                    .contains(query)
                    && !I18n.format(element.getTranslationKey())
                        .toLowerCase(Locale.ROOT)
                        .contains(query))
                    continue;
                entries.add(
                    new Entry(
                        id,
                        name,
                        new ResourceLocation(
                            id.getResourceDomain(),
                            "textures/spells/" + id.getResourcePath() + ".png")));
            }
            entries.sort(Comparator.comparing(Entry::name));
            for (int start = 0; start < entries.size(); start += 5) {
                pages.add(new Leaf(element, entries.subList(start, Math.min(start + 5, entries.size()))));
            }
        }
        if (offsets[SPELLS] >= pages.size()) offsets[SPELLS] = 0;
    }

    private void refresh() {
        offsets[tab] = 0;
        PlayerSpellData data = PlayerSpellData.getOrCreate(mc.thePlayer);
        if (tab == GUIDE) guideFrom(data);
        else pagesFrom(data);
    }

    private static String label(String name, Object... args) {
        return I18n.format("gui.uraltezauber.journal." + name, args);
    }

    private void text(String text, int x, int y, int max, int colour) {
        float scale = Math.min(1F, (float) max / Math.max(1, fontRendererObj.getStringWidth(text)));
        GL11.glPushMatrix();
        GL11.glTranslatef(left + x, top + y + 4 * (1 - scale), 0);
        GL11.glScalef(scale, scale, 1);
        fontRendererObj.drawString(text, 0, 0, colour);
        GL11.glPopMatrix();
    }

    private void centre(String title, int x) {
        text(title, x - fontRendererObj.getStringWidth(title) / 2, 19, 110, INK);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        int x = mouseX - left, y = mouseY - top;
        if (preview != null) {
            preview.drawSpread(left, top, width, height);
            String hover = ribbons(x, y);
            drawBack(x, y);
            preview.drawHints(mouseX, mouseY);
            if (hover != null) drawHoveringText(Collections.singletonList(hover), mouseX, mouseY, fontRendererObj);
            return;
        }
        GL11.glColor4f(1, 1, 1, 1);
        mc.getTextureManager()
            .bindTexture(PAPER);
        GuiSpellBook.drawTexturedQuad(left, top, 144, 180, 0, 0, 144, 180, 512, 256);
        GuiSpellBook.drawTexturedQuad(left + 144, top, 144, 180, 144, 0, -144, 180, 512, 256);
        String hover = ribbons(x, y);
        if (article != null) {
            guidePage(-1, x, y);
            drawBack(x, y);
            if (hover != null) drawHoveringText(Collections.singletonList(hover), mouseX, mouseY, fontRendererObj);
            return;
        }
        if (!searching) centre(label(TABS[tab]), 77);
        if (tab == STATS) stats(true, true);
        if (tab == LOG) log(-1);
        if (tab == SPELLS || tab == GUIDE) {
            String hint = drawSearch(x, y);
            if (hint != null) hover = hint;
            if (tab == GUIDE) guideRows(x, y, -1);
            else {
                String element = spellSpread(x, y);
                if (element != null) hover = element;
            }
        }
        if (offsets[tab] > 0) arrow(left + 25, top + 160, -1);
        if (offsets[tab] + 2 < size()) arrow(left + 260, top + 160, 1);
        if (hover != null) drawHoveringText(Collections.singletonList(hover), mouseX, mouseY, fontRendererObj);
    }

    private void drawBack(int x, int y) {
        String back = I18n.format("gui.back");
        int start = 210 - Math.min(54, fontRendererObj.getStringWidth(back)) / 2;
        arrow(left + start - 9, top + 160, -1);
        text(back, start, 156, 54, backAt(x, y) ? RED : INK);
    }

    private static void arrow(int x, int y, int direction) {
        drawRect(x - 3, y, x + 4, y + 1, 0xFF833524);
        for (int i = 0; i < 3; i++) {
            int tip = x + direction * (2 + i);
            drawRect(tip, y - 2 + i, tip + 1, y + 3 - i, 0xFF833524);
        }
    }

    private int ribbonAt(int x, int y) {
        for (int i = 0; i < TABS.length; i++) {
            int v = y - 17 - i * 24;
            if (x >= 287 && x < 287 + lengths[i] && v >= 0 && v < 20) return i;
        }
        return -1;
    }

    private String ribbons(int x, int y) {
        int hover = ribbonAt(x, y);
        long now = System.nanoTime();
        float step = (now - lastFrame) / 20000000F;
        lastFrame = now;
        for (int i = 0; i < TABS.length; i++) {
            int target = i == tab ? 26 : i == hover ? 22 : 21;
            lengths[i] += Math.max(-step, Math.min(step, target - lengths[i]));
            int u = left + 287, v = top + 17 + i * 24, length = Math.round(lengths[i]);
            for (int j = 0; j < 10; j++) {
                int end = u + length - j / 2;
                drawRect(u, v + j, end, v + j + 1, CLOTH[i]);
                drawRect(u, v + 19 - j, end, v + 20 - j, CLOTH[i]);
            }
            RenderHelper.enableGUIStandardItemLighting();
            itemRender.renderItemAndEffectIntoGUI(
                fontRendererObj,
                mc.getTextureManager(),
                icons[i],
                u + length / 2 - 9,
                v + 2);
            RenderHelper.disableStandardItemLighting();
            if (i == GUIDE && JournalStar.unread()) JournalStar.draw(u + length - 4, v + 2);
        }
        return hover < 0 ? null : label(TABS[hover]);
    }

    /** Draw the same ink as the opening spread, without creating a screen or handling input. */
    public void printLeaf(boolean right, ItemStack book) {
        int openTab = ItemArcaneJournal.tab(book);
        mc = net.minecraft.client.Minecraft.getMinecraft();
        fontRendererObj = mc.fontRenderer;
        left = right ? -144 : 0;
        top = 0;
        mc.getTextureManager()
            .bindTexture(PAPER);
        GuiSpellBook
            .drawTexturedQuad(right ? 0 : 8, 8, 136, 164, right ? 144 : 8, 8, right ? -136 : 136, 164, 512, 256);
        if (openTab == GUIDE) {
            article = ItemArcaneJournal.guide(book, mc.thePlayer);
            if (article != null) guidePage(right ? 1 : 0, -1, -1);
            else {
                if (!right) {
                    centre(label("guide"), 77);
                    guideFrom(PlayerSpellData.getOrCreate(mc.thePlayer));
                }
                guideRows(-1, -1, right ? 1 : 0);
            }
            return;
        }
        if (!right) centre(label(TABS[openTab]), 77);
        if (openTab == STATS) stats(!right, right);
        else {
            if (!right) {
                PlayerSpellData data = PlayerSpellData.getOrCreate(mc.thePlayer);
                if (openTab == LOG) logFrom(data);
                else pagesFrom(data);
            }
            if (openTab == LOG) log(right ? 1 : 0);
            else spellRows(-1, -1, right ? 1 : 0);
        }
    }

    private void stats(boolean readings, boolean affinities) {
        MagicStats mage = MagicStats.getOrCreate(mc.thePlayer);
        if (readings) {
            meter(0, "mana", mage.getReserve(), mage.getCapacity(), 0xFF48659B);
            meter(1, "stamina", mage.getStamina(), mage.getMaxStamina(), 0xFF647830);
            meter(2, "composure", mage.getComposure(), mage.getMaxComposure(), 0xFF805379);
            reading(3, "outflux", String.format(Locale.ROOT, "%.1f / tick", mage.getOutflux()));
            reading(4, "influx", String.format(Locale.ROOT, "%.3f / tick", mage.getInflux()));
        }
        if (!affinities) return;
        centre(label("affinities"), 211);
        for (MagicElement element : MagicElement.values()) {
            if (!element.playable()) continue;
            int y = 50 + 22 * element.ordinal();
            ElementSymbols.draw(element, left + 157, top + y - 2, 12, .75F, 1);
            text(I18n.format(element.getTranslationKey()), 175, y, 54, INK);
            text(String.format(Locale.ROOT, "%.2f×", mage.getAffinity(element)), 236, y, 34, INK);
        }
    }

    private void reading(int row, String key, String value) {
        int y = 50 + 22 * row;
        text(label(key), 19, y, 55, INK);
        int size = Math.min(56, fontRendererObj.getStringWidth(value));
        text(value, 132 - size, y, size, INK);
    }

    private void meter(int row, String key, double value, double max, int colour) {
        reading(row, key, Math.round(value) + " / " + Math.round(max));
        int x = left + 19, y = top + 61 + 22 * row;
        drawRect(x, y, x + 113, y + 1, 0x449A6B39);
        if (max > 0) drawRect(x, y, x + (int) Math.round(113 * Math.min(1, value / max)), y + 1, colour);
    }

    private void log(int side) {
        if (offsets[LOG] >= logPages.size()) offsets[LOG] = 0;
        if (!logPages.isEmpty()) {
            List<Day> first = logPages.get(offsets[LOG]);
            List<Day> last = logPages.get(Math.min(offsets[LOG] + 1, logPages.size() - 1));
            long high = first.get(0).day, low = last.get(last.size() - 1).day;
            if (side != 0 && low != high) centre(label("range", high, low), 211);
        }
        if (side != 1 && logPages.isEmpty()) text(label("no_growth"), 19, 51, 110, FADED);
        for (int i = 0; i < 2 && offsets[LOG] + i < logPages.size(); i++) {
            if (side >= 0 && side != i) continue;
            int x = i == 0 ? 19 : 156, y = 46;
            for (Day day : logPages.get(offsets[LOG] + i)) {
                text(label("day", day.day), x, y, 114, RED);
                y += 15;
                for (String line : day.changes) {
                    text(line, x, y, 114, INK);
                    y += 12;
                }
                y += 7;
            }
        }
    }

    private String drawSearch(int x, int y) {
        String hover = null;
        if (searching) {
            search.drawTextBox();
            text("x", 122, 19, 10, RED);
        } else {
            int u = left + 120, v = top + 19;
            int ink = 0xFF78512E;
            drawRect(u + 1, v, u + 5, v + 1, ink);
            drawRect(u, v + 1, u + 1, v + 5, ink);
            drawRect(u + 5, v + 1, u + 6, v + 5, ink);
            drawRect(u + 1, v + 5, u + 5, v + 6, ink);
            for (int i = 5; i < 9; i++) drawRect(u + i, v + i, u + i + 1, v + i + 1, 0xFF78512E);
            if (x >= 115 && x <= 133 && y >= 14 && y < 33) hover = label(tab == GUIDE ? "guide.search" : "search");
        }
        return hover;
    }

    private String spellSpread(int x, int y) {
        String hover = null;
        for (MagicElement element : MagicElement.values()) {
            if (!element.playable()) continue;
            int u = 164 + element.ordinal() * 21;
            boolean over = y >= 14 && y < 33 && x >= u - 4 && x < u + 17;
            if (over) hover = I18n.format(element.getTranslationKey());
            float alpha = over || filter == null || element == filter ? 1 : .42F;
            ElementSymbols.draw(element, left + u, top + 17, 13, .8F, alpha);
            if (element == filter) drawRect(left + u + 5, top + 32, left + u + 8, top + 34, 0xFF883925);
        }
        spellRows(x, y, -1);
        return hover;
    }

    private void spellRows(int x, int y, int side) {
        if (side != 1 && pages.isEmpty()) text(
            label(
                filter == null && (search == null || search.getText()
                    .isEmpty()) ? "empty" : "no_matches"),
            20,
            50,
            110,
            FADED);
        for (int i = 0; i < 2 && offsets[SPELLS] + i < pages.size(); i++) {
            if (side >= 0 && side != i) continue;
            Leaf leaf = pages.get(offsets[SPELLS] + i);
            int u = i == 0 ? 19 : 156;
            text(I18n.format(leaf.element.getTranslationKey()), u, 45, 112, FADED);
            int v = 57;
            for (Entry entry : leaf.spells) {
                boolean over = x >= u && x < u + 114 && y >= v && y < v + 19;
                GL11.glColor4f(1, 1, 1, 1);
                mc.getTextureManager()
                    .bindTexture(entry.icon);
                GuiSpellBook.drawTexturedQuad(left + u, top + v + 1, 16, 16, 0, 0, 32, 32, 32, 32);
                text(entry.name, u + 21, v + 5, 93, over ? RED : INK);
                v += 19;
            }
        }
    }

    private void guideFrom(PlayerSpellData data) {
        guide.clear();
        String query = tab != GUIDE || search == null ? ""
            : search.getText()
                .trim()
                .toLowerCase(Locale.ROOT);
        for (GuideEntry entry : GuideEntry.values()) {
            if (data.hasGuideEntry(entry) && label("guide." + entry.key).toLowerCase(Locale.ROOT)
                .contains(query)) {
                guide.add(entry);
            }
        }
        if (offsets[GUIDE] * GUIDE_ROWS >= guide.size()) offsets[GUIDE] = 0;
    }

    private GuideEntry guideAt(int x, int y) {
        int side = x < 144 ? 0 : 1;
        int u = side == 0 ? 19 : 156;
        if (x < u || x >= u + 114 || y < 43 || y >= 43 + GUIDE_ROWS * 21) return null;
        int index = (offsets[GUIDE] + side) * GUIDE_ROWS + (y - 43) / 21;
        return index < guide.size() ? guide.get(index) : null;
    }

    private void guideRows(int x, int y, int side) {
        if (guide.isEmpty() && side != 1) text(label("guide.no_matches"), 19, 50, 110, FADED);
        GuideEntry hover = guideAt(x, y);
        PlayerSpellData data = PlayerSpellData.getOrCreate(mc.thePlayer);
        for (int i = 0; i < 2 * GUIDE_ROWS; i++) {
            int index = offsets[GUIDE] * GUIDE_ROWS + i;
            if (index >= guide.size()) break;
            int column = i / GUIDE_ROWS;
            if (side >= 0 && side != column) continue;
            int u = column == 0 ? 19 : 156, v = 43 + i % GUIDE_ROWS * 21;
            GuideEntry entry = guide.get(index);
            ItemStack icon = switch (entry) {
                case WAND -> wand;
                case WAND_LIMIT -> apprenticeWand;
                case FUSION -> bench;
                case CASTING -> casting;
                case CRYSTALS -> crystal;
                case LECTERN -> icons[GUIDE];
                default -> null;
            };
            if (icon != null) guideIcon(icon, u, v + 2);
            int inset = icon == null ? 0 : 20;
            text(label("guide." + entry.key), u + inset, v + 6, 103 - inset, entry == hover ? RED : INK);
            if (data.unread(entry)) JournalStar.draw(left + u + 109, top + v + 9);
        }
    }

    private void guideIcon(ItemStack stack, int x, int y) {
        GL11.glColor4f(1, 1, 1, 1);
        RenderHelper.enableGUIStandardItemLighting();
        itemRender.renderItemAndEffectIntoGUI(fontRendererObj, mc.getTextureManager(), stack, left + x, top + y);
        RenderHelper.disableStandardItemLighting();
    }

    private void guidePage(int side, int x, int y) {
        String key = "guide." + article.key;
        if (side != 1) {
            centre(label(key), 77);
            fontRendererObj.drawSplitString(label(key + ".body").replace("\\n", "\n"), left + 19, top + 44, 112, INK);
        }
        if (side == 0) return;
        switch (article) {
            case WAND -> guideRecipe(wand, wandRecipe, x, y);
            case FUSION -> {
                centre(bench.getDisplayName(), 211);
                fontRendererObj.drawSplitString(label(key + ".more"), left + 157, top + 44, 111, INK);
            }
            case LECTERN -> guideRecipe(icons[GUIDE], lecternRecipe, x, y);
            case CASTING -> {
                centre(label(key + ".right"), 211);
                fontRendererObj
                    .drawSplitString(label(key + ".more").replace("\\n", "\n"), left + 157, top + 44, 111, INK);
                guideIcon(icons[GUIDE], 157, 121);
                text(label("guide.lectern"), 178, 125, 67, lecternLinkAt(x, y) ? RED : INK);
                if (PlayerSpellData.getOrCreate(mc.thePlayer)
                    .unread(GuideEntry.LECTERN)) {
                    JournalStar.draw(left + 249, top + 128);
                }
                arrow(left + 262, top + 129, 1);
            }
        }
    }

    private boolean lecternLinkAt(int x, int y) {
        return article == GuideEntry.CASTING && x >= 156 && x < 270 && y >= 119 && y < 139;
    }

    private void guideRecipe(ItemStack result, ItemStack[] recipe, int x, int y) {
        centre(article == GuideEntry.LECTERN ? I18n.format("container.crafting") : result.getDisplayName(), 211);
        ItemStack hover = null;
        for (int i = 0; i < recipe.length; i++) {
            int u = 182 + i % 3 * 20, v = 43 + i / 3 * 20;
            drawRect(left + u, top + v, left + u + 18, top + v + 18, 0x25785231);
            ItemStack ingredient = recipe[i];
            if (ingredient == null) continue;
            guideIcon(ingredient, u + 1, v + 1);
            if (x >= u && x < u + 18 && y >= v && y < v + 18) hover = ingredient;
        }
        arrowDown(left + 211, top + 111);
        guideIcon(result, 203, 122);
        if (x >= 203 && x < 219 && y >= 122 && y < 138) hover = result;
        if (hover != null) renderToolTip(hover, left + x, top + y);
    }

    private static void arrowDown(int x, int y) {
        drawRect(x, y - 4, x + 1, y + 4, 0xFF833524);
        for (int i = 0; i < 3; i++) drawRect(x - 2 + i, y + 2 + i, x + 3 - i, y + 3 + i, 0xFF833524);
    }

    private int size() {
        if (tab == GUIDE) return (guide.size() + GUIDE_ROWS - 1) / GUIDE_ROWS;
        return tab == SPELLS ? pages.size() : tab == LOG ? logPages.size() : 0;
    }

    private void turn(int direction) {
        int next = offsets[tab] + 2 * direction;
        if (next >= 0 && next < size()) offsets[tab] = next;
    }

    private void toggleSearch() {
        searching = !searching;
        search.setFocused(searching);
        if (!searching) {
            search.setText("");
            refresh();
        }
    }

    private boolean backAt(int x, int y) {
        return x >= 171 && x < 246 && y >= 151 && y <= 168;
    }

    private void bookmark(int action) {
        if (reading == null) return;
        if (action >= 128) mc.playerController.sendEnchantPacket(reading.windowId, 128 | (action >> 7));
        mc.playerController.sendEnchantPacket(reading.windowId, action & 127);
    }

    private void openArticle(GuideEntry entry) {
        if (entry == null) return;
        PlayerSpellData data = PlayerSpellData.getOrCreate(mc.thePlayer);
        if (!data.hasGuideEntry(entry)) return;
        article = entry;
        // A single-player book may pause the server until it closes.
        data.readGuideEntry(entry);
        bookmark(JournalContainer.guideButton(entry));
    }

    private void selectTab(int next) {
        if (searching && next != tab) toggleSearch();
        preview = null;
        article = previousArticle = null;
        tab = next;
        bookmark(next);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        int x = mouseX - left, y = mouseY - top;
        if ((preview != null || article != null) && (button == 1 || button == 0 && backAt(x, y))) {
            if (previousArticle != null) {
                openArticle(previousArticle);
                previousArticle = null;
            } else selectTab(tab);
            return;
        }
        if (button != 0) return;
        int ribbon = ribbonAt(x, y);
        if (ribbon >= 0) {
            selectTab(ribbon);
            return;
        }
        if (lecternLinkAt(x, y)) {
            previousArticle = article;
            openArticle(GuideEntry.LECTERN);
            return;
        }
        if (preview != null || article != null) return;
        if (y >= 154 && y < 169 && (x >= 15 && x < 34 || x >= 253 && x < 274)) {
            turn(x < 144 ? -1 : 1);
            return;
        }
        if (tab != SPELLS && tab != GUIDE) return;
        if (y >= 14 && y < 33) {
            if (x >= 115 && x <= 133) toggleSearch();
            else if (searching && x >= 19 && x < 115) search.mouseClicked(mouseX, mouseY, button);
            else if (tab == SPELLS && x >= 160 && x < 265) {
                MagicElement selected = MagicElement.values()[(x - 160) / 21];
                filter = filter == selected ? null : selected;
                refresh();
            }
        }
        if (tab == GUIDE) {
            openArticle(guideAt(x, y));
            return;
        }
        if (y < 57 || y >= 152) return;
        int column = x < 144 ? 0 : 1;
        int u = column == 0 ? 19 : 156;
        int index = offsets[SPELLS] + column;
        if (x < u || x >= u + 114 || index >= pages.size()) return;
        Leaf page = pages.get(index);
        int row = (y - 57) / 19;
        if (row < page.spells.size()) {
            ResourceLocation id = page.spells.get(row).id;
            preview = new GuiSpellBook(ModItems.SPELL_BOOK.createStack(id));
            if (reading != null) bookmark(reading.button(id));
        }
    }

    @Override
    public void updateScreen() {
        if (searching) search.updateCursorCounter();
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        // The inventory key closes the journal, as it closes inventories, unless it is typed into the search
        if (keyCode == Keyboard.KEY_ESCAPE || keyCode == mc.gameSettings.keyBindInventory.getKeyCode() && !searching) {
            if (reading == null) super.keyTyped(typedChar, Keyboard.KEY_ESCAPE);
            else mc.thePlayer.closeScreen();
            return;
        }
        if (preview != null || article != null) return;
        if (searching) {
            if (search.textboxKeyTyped(typedChar, keyCode)) refresh();
            return;
        }
        if ((tab == SPELLS || tab == GUIDE) && typedChar == '/') toggleSearch();
        else if (keyCode == Keyboard.KEY_LEFT || keyCode == Keyboard.KEY_PRIOR) turn(-1);
        else if (keyCode == Keyboard.KEY_RIGHT || keyCode == Keyboard.KEY_NEXT) turn(1);
        else super.keyTyped(typedChar, keyCode);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return ClientConfig.booksPauseGame;
    }
}
