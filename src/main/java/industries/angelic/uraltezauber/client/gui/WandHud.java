package industries.angelic.uraltezauber.client.gui;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent.ElementType;
import net.minecraftforge.common.MinecraftForge;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.wand.WandData;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.client.audio.WandChargeEffects;
import industries.angelic.uraltezauber.client.input.WandBlockUse;
import industries.angelic.uraltezauber.client.render.SpellColours;
import industries.angelic.uraltezauber.common.compat.hand.CastingHand;
import industries.angelic.uraltezauber.common.compat.hand.PlayerHandCompat;
import industries.angelic.uraltezauber.common.magic.MagicElement;
import industries.angelic.uraltezauber.common.player.SpellDiscovery;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;
import industries.angelic.uraltezauber.common.spell.SpellTranslations;
import industries.angelic.uraltezauber.common.world.SpellGlyphData;
import industries.angelic.uraltezauber.config.ClientConfig;

@SideOnly(Side.CLIENT)
public final class WandHud extends Gui {

    private static final WandHud INSTANCE = new WandHud();

    private static final ResourceLocation DEFAULT_SKIN = new ResourceLocation(
        UralteZauber.MODID,
        "textures/gui/spell_hud/default.png");
    /** The symbol after the selected spell's name, and the room it takes from the name. */
    private static final int SYMBOL_SIZE = 9, SYMBOL_ROOM = SYMBOL_SIZE + 3;
    private static final ResourceLocation UNKNOWN_SPELL_ICON = new ResourceLocation(
        UralteZauber.MODID,
        "textures/spells/none.png");
    private static final ResourceLocation CHARGE_METER = new ResourceLocation(
        UralteZauber.MODID,
        "textures/gui/spell_charge_meter.png");

    private static final int WIDTH = 128;
    private static final int HEIGHT = 50;
    private static final int SPELL_ICON_SIZE = 32;
    private static final int SPELL_ICON_INSET_X = 2;
    private static final int SPELL_ICON_INSET_Y = 2;
    private static final int TEXT_INSET_X = 42;
    private static final int TEXT_INSET_Y = 18;
    private static final int SPELL_CASCADE_X = 2;
    private static final int SPELL_CASCADE_Y = 8;
    private static final int COOLDOWN_X = 42;
    private static final int COOLDOWN_Y = 2;
    private static final int COOLDOWN_LENGTH = 79;
    private static final int COOLDOWN_HEIGHT = 3;
    private static final int HALF_HOTBAR_CLEARANCE = 97;
    private static final int SWITCH_TIME = 4;
    private static final int PENDING_SWITCH_TIMEOUT = 20;
    private static final float ADJACENT_NAME_SCALE = 0.5F;
    private static final int ADJACENT_NAME_COLOR = 0x4DFFFFFF;
    private static final int CHARGE_METER_WIDTH = 25;
    private static final int CHARGE_METER_HEIGHT = 9;
    private static final int CHARGE_METER_TEXTURE_SIZE = 32;

    private static boolean initialized;
    private static int pendingDirection;
    private static int pendingSwitchTicks;

    private int switchTimer;
    private int lastHotbarSlot = -1;
    private int lastSelectedSlot = -1;

    public static void init() {
        if (initialized) {
            throw new IllegalStateException("Uralte Zauber wand HUD is already initialized");
        }
        initialized = true;
        MinecraftForge.EVENT_BUS.register(INSTANCE);
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
    }

    public static void expectSpellSwitch(int direction) {
        if (direction != -1 && direction != 1) {
            throw new IllegalArgumentException("Spell switch direction must be -1 or 1");
        }
        pendingDirection = direction;
        pendingSwitchTicks = PENDING_SWITCH_TIMEOUT;
    }

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        if (industries.angelic.uraltezauber.common.spell.Possession.active(Minecraft.getMinecraft().thePlayer)) {
            resetSelectionTracking();
            return;
        }
        if (event.type == ElementType.CROSSHAIRS) {
            renderChargeMeter(event);
            return;
        }
        if ((event.type != ElementType.HOTBAR && event.type != ElementType.TEXT) || !ClientConfig.showWandHud) {
            return;
        }
        boolean textLayer = event.type == ElementType.TEXT;

        Minecraft minecraft = Minecraft.getMinecraft();
        EntityPlayer player = minecraft.thePlayer;
        if (player == null || minecraft.playerController == null) {
            resetSelectionTracking();
            return;
        }

        CastingHand hand = PlayerHandCompat.getPreferredWandHand(player);
        ItemStack stack = hand == null ? null : PlayerHandCompat.getItem(player, hand);
        if (stack == null || !(stack.getItem() instanceof WandItem wand)) {
            resetSelectionTracking();
            return;
        }

        int slotCount = wand.getSpellSlotCount(stack);
        if (slotCount <= 0) {
            return;
        }
        List<ResourceLocation> spells = WandData.getSpells(stack, slotCount);
        int selectedSlot = WandData.getSelectedSlot(stack, slotCount);
        updateSelectionAnimation(PlayerHandCompat.getSlot(player, hand), spells, selectedSlot);

        int screenWidth = event.resolution.getScaledWidth(), screenHeight = event.resolution.getScaledHeight();
        if (screenWidth / 2 - HALF_HOTBAR_CLEARANCE <= 0 || !HudSlots.WAND.begin(event.resolution)) {
            return;
        }
        try {
            renderScaled(
                minecraft,
                player,
                stack,
                wand,
                spells,
                selectedSlot,
                screenWidth,
                screenHeight,
                event.partialTicks,
                textLayer);
        } finally {
            HudSlots.WAND.end();
        }
    }

    /** The HUD in the screen's lower left, shrunk to stay clear of the hotbar on a narrow screen. */
    private void renderScaled(Minecraft minecraft, EntityPlayer player, ItemStack stack, WandItem wand,
        List<ResourceLocation> spells, int selectedSlot, int screenWidth, int screenHeight, float partialTicks,
        boolean textLayer) {
        float scale = scale(screenWidth);
        int logicalHeight = (int) Math.ceil(screenHeight / scale);
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glScalef(scale, scale, 1);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glColor4f(1, 1, 1, 1);
            renderHud(
                minecraft,
                player,
                stack,
                wand,
                spells,
                selectedSlot,
                0,
                logicalHeight - HEIGHT,
                partialTicks,
                textLayer);
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    private static float scale(int screenWidth) {
        return Math.max(0.01F, Math.min(1, (float) (screenWidth / 2 - HALF_HOTBAR_CLEARANCE) / WIDTH));
    }

    /** Where the HUD is drawn, as x, y, width and height. */
    static int[] defaultBounds(int screenWidth, int screenHeight) {
        float scale = scale(screenWidth);
        int logicalHeight = (int) Math.ceil(screenHeight / scale);
        return new int[] { 0, Math.round((logicalHeight - HEIGHT) * scale), Math.round(WIDTH * scale),
            Math.round(HEIGHT * scale) };
    }

    /** A sample for Dashboard's editor: an apprentice's wand with three spells, the middle one selected. */
    static void drawSample(int[] bounds, int screenWidth, int screenHeight) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.thePlayer == null
            || !(industries.angelic.uraltezauber.common.item.ModItems.APPRENTICE_WAND instanceof WandItem wand)) return;
        ItemStack stack = new ItemStack(industries.angelic.uraltezauber.common.item.ModItems.APPRENTICE_WAND);
        List<ResourceLocation> spells = java.util.Arrays.asList(
            industries.angelic.uraltezauber.common.spell.SpellIds.LIGHT,
            industries.angelic.uraltezauber.common.spell.SpellIds.FIREBALL,
            industries.angelic.uraltezauber.common.spell.SpellIds.SHIELD);
        for (boolean textLayer : new boolean[] { false, true }) INSTANCE.renderScaled(
            minecraft,
            minecraft.thePlayer,
            stack,
            wand,
            spells,
            1,
            screenWidth,
            screenHeight,
            1,
            textLayer);
    }

    /** Where the charge meter is drawn, over the crosshair. */
    static int[] chargeMeterBounds(int screenWidth, int screenHeight) {
        return new int[] { screenWidth / 2 - CHARGE_METER_WIDTH / 2, screenHeight / 2 - CHARGE_METER_HEIGHT / 2,
            CHARGE_METER_WIDTH, CHARGE_METER_HEIGHT };
    }

    /** A sample charge meter for Dashboard's editor, half charged. */
    static void drawChargeMeterSample(int[] bounds, int screenWidth, int screenHeight) {
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(1, 1, 1, 1);
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(CHARGE_METER);
        drawMeter(bounds[0], bounds[1], CHARGE_METER_WIDTH / 4);
        GL11.glDisable(GL11.GL_BLEND);
    }

    private void renderChargeMeter(RenderGameOverlayEvent.Post event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        EntityPlayer player = minecraft.thePlayer;
        if (!ClientConfig.showChargeMeter || player == null
            || minecraft.gameSettings.showDebugInfo
            || minecraft.gameSettings.thirdPersonView != 0) {
            return;
        }
        float progress = WandBlockUse.pointing(player) ? WandBlockUse.progress(player, event.partialTicks)
            : WandChargeEffects.INSTANCE.progress(player, event.partialTicks);
        if (progress <= 0) {
            return;
        }

        int x = event.resolution.getScaledWidth() / 2 - CHARGE_METER_WIDTH / 2;
        int y = event.resolution.getScaledHeight() / 2 - CHARGE_METER_HEIGHT / 2;
        int renderedWidth = (int) (CHARGE_METER_WIDTH / 2F * progress);
        if (renderedWidth <= 0
            || !HudSlots.CHARGE_METER.begin(event.resolution, x, y, CHARGE_METER_WIDTH, CHARGE_METER_HEIGHT)) {
            return;
        }

        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glColor4f(1, 1, 1, 1);
            minecraft.getTextureManager()
                .bindTexture(CHARGE_METER);
            if (WandBlockUse.pointing(player)) {
                // The white meter would disappear on a light page.
                GL11.glColor4f(.14F, .07F, .04F, .85F);
                drawMeter(x, y + 1, renderedWidth);
                GL11.glColor4f(1, 1, 1, 1);
            }
            drawMeter(x, y, renderedWidth);
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
            HudSlots.CHARGE_METER.end();
        }
    }

    private static void drawMeter(int x, int y, int width) {
        int offset = CHARGE_METER_WIDTH - width;
        drawTexturedQuad(
            x,
            y,
            width,
            CHARGE_METER_HEIGHT,
            0,
            0,
            width,
            CHARGE_METER_HEIGHT,
            CHARGE_METER_TEXTURE_SIZE,
            CHARGE_METER_TEXTURE_SIZE);
        drawTexturedQuad(
            x + offset,
            y,
            width,
            CHARGE_METER_HEIGHT,
            offset,
            0,
            width,
            CHARGE_METER_HEIGHT,
            CHARGE_METER_TEXTURE_SIZE,
            CHARGE_METER_TEXTURE_SIZE);
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (switchTimer > 0) {
            switchTimer--;
        } else if (switchTimer < 0) {
            switchTimer++;
        }
        if (pendingSwitchTicks > 0 && --pendingSwitchTicks == 0) {
            pendingDirection = 0;
        }
    }

    private void renderHud(Minecraft minecraft, EntityPlayer player, ItemStack stack, WandItem wand,
        List<ResourceLocation> spells, int selectedSlot, int x, int y, float partialTicks, boolean textLayer) {
        ResourceLocation selectedSpell = spells.get(selectedSlot);
        int cooldown = WandData.getCooldown(stack, spells.size(), selectedSlot);
        if (!textLayer) {
            renderBackground(
                minecraft,
                player,
                stack,
                selectedSpell,
                spells.size(),
                selectedSlot,
                cooldown,
                x,
                y,
                partialTicks);
            return;
        }

        ResourceLocation previousSpell = adjacentSpell(spells, selectedSlot, -1);
        ResourceLocation nextSpell = adjacentSpell(spells, selectedSlot, 1);
        String previousName = formattedSpellName(player, previousSpell, !canForm(player, previousSpell));
        String selectedName = formattedSpellName(
            player,
            selectedSpell,
            cooldown > 0 || !canForm(player, selectedSpell));
        String nextName = formattedSpellName(player, nextSpell, !canForm(player, nextSpell));
        SpellDefinition selected = SpellDataManager.current()
            .get(selectedSpell);
        MagicElement element = selected != null && !WandData.EMPTY_SPELL.equals(selectedSpell)
            && isDiscovered(player, selectedSpell) ? MagicElement.of(selected.getElement()) : null;
        renderSpellNames(
            minecraft.fontRenderer,
            x,
            y,
            previousName,
            selectedName,
            nextName,
            nameRgb(previousSpell),
            nameRgb(selectedSpell),
            nameRgb(nextSpell),
            element,
            partialTicks);
    }

    private void renderBackground(Minecraft minecraft, EntityPlayer player, ItemStack stack,
        ResourceLocation selectedSpell, int slotCount, int selectedSlot, int cooldown, int x, int y,
        float partialTicks) {
        ResourceLocation spellIcon = isDiscovered(player, selectedSpell) ? spellIcon(selectedSpell)
            : UNKNOWN_SPELL_ICON;

        minecraft.getTextureManager()
            .bindTexture(spellIcon);
        // A spell beyond the mage's outflux is greyed, as one still cooling down
        if (!canForm(player, selectedSpell)) GL11.glColor4f(0.4F, 0.4F, 0.4F, 1);
        drawTexturedQuad(
            x + SPELL_ICON_INSET_X,
            y + HEIGHT - SPELL_ICON_INSET_Y - SPELL_ICON_SIZE,
            SPELL_ICON_SIZE,
            SPELL_ICON_SIZE,
            0,
            0,
            SPELL_ICON_SIZE,
            SPELL_ICON_SIZE,
            SPELL_ICON_SIZE,
            SPELL_ICON_SIZE);
        GL11.glColor4f(1, 1, 1, 1);
        minecraft.getTextureManager()
            .bindTexture(DEFAULT_SKIN);
        // A spell of the new magic has no cooldown to show, nor has creative mode: the frame without the chain
        boolean noCooldown = player.capabilities.isCreativeMode
            || industries.angelic.uraltezauber.common.magic.ChanneledSpells.isChanneled(selectedSpell);
        int textureU = noCooldown ? WIDTH : 0;
        drawTexturedModalRect(x, y, textureU, 0, WIDTH, HEIGHT);

        if (noCooldown) {
            return;
        }
        int maximumCooldown = WandData.getMaximumCooldown(stack, slotCount, selectedSlot);
        float progress = maximumCooldown <= 0 ? 1
            : clamp((maximumCooldown - cooldown + partialTicks) / maximumCooldown, 0, 1);
        int length = (int) (progress * COOLDOWN_LENGTH);
        if (length > 0) {
            drawTexturedModalRect(
                x + COOLDOWN_X,
                y + HEIGHT - COOLDOWN_Y - COOLDOWN_HEIGHT,
                COOLDOWN_X,
                HEIGHT,
                length,
                COOLDOWN_HEIGHT);
        }
    }

    /**
     * The names in their spells' colours, and after the selected one, its element's symbol in the element's colour.
     */
    private void renderSpellNames(FontRenderer font, int x, int y, String previousName, String selectedName,
        String nextName, int previousRgb, int selectedRgb, int nextRgb, MagicElement element, float partialTicks) {
        int selectedX = x + TEXT_INSET_X;
        int selectedY = y + HEIGHT - TEXT_INSET_Y - font.FONT_HEIGHT / 2 - 1;
        int maximumWidth = WIDTH - TEXT_INSET_X;

        if (switchTimer == 0) {
            drawScaledString(
                font,
                previousName,
                selectedX - SPELL_CASCADE_X,
                selectedY - SPELL_CASCADE_Y - 1,
                ADJACENT_NAME_SCALE,
                ADJACENT_NAME_COLOR & 0xFF000000 | previousRgb,
                maximumWidth + SPELL_CASCADE_X);
            int room = element == null ? maximumWidth : maximumWidth - SYMBOL_ROOM;
            drawScaledString(font, selectedName, selectedX, selectedY, 1, 0xFF000000 | selectedRgb, room);
            if (element != null) {
                int width = font.getStringWidth(selectedName);
                float drawn = width <= 0 ? 0 : width * Math.min(1, (float) room / width);
                ElementSymbols.draw(element, selectedX + drawn + 3, selectedY - 1, SYMBOL_SIZE);
            }
            drawScaledString(
                font,
                nextName,
                selectedX + SPELL_CASCADE_X,
                selectedY + SPELL_CASCADE_Y,
                ADJACENT_NAME_SCALE,
                ADJACENT_NAME_COLOR & 0xFF000000 | nextRgb,
                maximumWidth - SPELL_CASCADE_X);
            return;
        }

        float progress = (SWITCH_TIME - Math.abs(switchTimer) + partialTicks) / SWITCH_TIME;
        boolean reverse = switchTimer < 0;
        if (reverse) {
            progress = 1 - progress;
        }

        float previousX = selectedX - SPELL_CASCADE_X * progress;
        float nextX = selectedX + SPELL_CASCADE_X * (1 - progress);
        float previousY = selectedY - (SPELL_CASCADE_Y + 1) * progress;
        float nextY = selectedY + SPELL_CASCADE_Y * (1 - progress);
        float previousScale = ADJACENT_NAME_SCALE + (1 - ADJACENT_NAME_SCALE) * (1 - progress);
        float nextScale = ADJACENT_NAME_SCALE + (1 - ADJACENT_NAME_SCALE) * progress;
        int previousColor = translucentWhite(0.3F + 0.7F * (1 - progress));
        int nextColor = translucentWhite(0.3F + 0.7F * progress);

        if (reverse) {
            drawScaledString(
                font,
                selectedName,
                previousX,
                previousY,
                previousScale,
                previousColor & 0xFF000000 | selectedRgb,
                maximumWidth);
            drawScaledString(font, nextName, nextX, nextY, nextScale, nextColor & 0xFF000000 | nextRgb, maximumWidth);
        } else {
            drawScaledString(
                font,
                previousName,
                previousX,
                previousY,
                previousScale,
                previousColor & 0xFF000000 | previousRgb,
                maximumWidth);
            drawScaledString(
                font,
                selectedName,
                nextX,
                nextY,
                nextScale,
                nextColor & 0xFF000000 | selectedRgb,
                maximumWidth);
        }
    }

    private void updateSelectionAnimation(int hotbarSlot, List<ResourceLocation> spells, int selectedSlot) {
        if (lastHotbarSlot != hotbarSlot || lastSelectedSlot < 0) {
            lastHotbarSlot = hotbarSlot;
            lastSelectedSlot = selectedSlot;
            pendingDirection = 0;
            pendingSwitchTicks = 0;
            switchTimer = 0;
            return;
        }
        if (lastSelectedSlot == selectedSlot) {
            return;
        }

        int direction = pendingDirection != 0 ? pendingDirection
            : inferDirection(spells, lastSelectedSlot, selectedSlot);
        switchTimer = direction > 0 ? SWITCH_TIME : -SWITCH_TIME;
        lastSelectedSlot = selectedSlot;
        pendingDirection = 0;
        pendingSwitchTicks = 0;
    }

    private void resetSelectionTracking() {
        lastHotbarSlot = -1;
        lastSelectedSlot = -1;
        switchTimer = 0;
        pendingDirection = 0;
        pendingSwitchTicks = 0;
    }

    private static int inferDirection(List<ResourceLocation> spells, int previousSlot, int selectedSlot) {
        return Math.floorMod(previousSlot + 1, spells.size()) == selectedSlot ? 1 : -1;
    }

    private static ResourceLocation adjacentSpell(List<ResourceLocation> spells, int selectedSlot, int direction) {
        return spells.get(Math.floorMod(selectedSlot + direction, spells.size()));
    }

    /** A spell's name in its own colour; an empty slot's in plain white. */
    private static int nameRgb(ResourceLocation spell) {
        return WandData.EMPTY_SPELL.equals(spell) ? 0xFFFFFF : SpellColours.rgb(spell);
    }

    private static boolean isDiscovered(EntityPlayer player, ResourceLocation spell) {
        if (WandData.EMPTY_SPELL.equals(spell)) {
            return true;
        }
        return SpellDiscovery.isVisibleTo(player, spell);
    }

    private static String formattedSpellName(EntityPlayer player, ResourceLocation spell, boolean coolingDown) {
        if (!isDiscovered(player, spell)) {
            return "\u00A79" + SpellGlyphData.getClientName(spell);
        }
        // Otherwise drawn in the spell's own colour
        if (coolingDown) return "\u00A78" + SpellTranslations.displayName(spell);
        return SpellDataManager.current()
            .get(spell) == null ? "\u00A77" + SpellTranslations.displayName(spell)
                : SpellTranslations.displayName(spell);
    }

    private static boolean canForm(EntityPlayer player, ResourceLocation spell) {
        return spell == null || industries.angelic.uraltezauber.common.magic.ChanneledSpells.canForm(player, spell);
    }

    private static ResourceLocation spellIcon(ResourceLocation spell) {
        return new ResourceLocation(spell.getResourceDomain(), "textures/spells/" + spell.getResourcePath() + ".png");
    }

    private static void drawScaledString(FontRenderer font, String text, float x, float y, float preferredScale,
        int color, float maximumWidth) {
        if (text.isEmpty() || maximumWidth <= 0) {
            return;
        }
        int stringWidth = font.getStringWidth(text);
        if (stringWidth <= 0) {
            return;
        }
        float scale = Math.min(preferredScale, maximumWidth / stringWidth);
        y += (font.FONT_HEIGHT - font.FONT_HEIGHT * scale) / 2;
        GL11.glPushMatrix();
        GL11.glTranslatef(x, y, 0);
        GL11.glScalef(scale, scale, 1);
        font.drawStringWithShadow(text, 0, 0, color);
        GL11.glPopMatrix();
    }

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

    private static int translucentWhite(float alpha) {
        return Math.round(clamp(alpha, 0, 1) * 255) << 24 | 0xFFFFFF;
    }

    private static float clamp(float value, float minimum, float maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    private WandHud() {}
}
