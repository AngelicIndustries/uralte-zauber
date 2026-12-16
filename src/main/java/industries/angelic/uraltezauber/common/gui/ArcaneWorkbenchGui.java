package industries.angelic.uraltezauber.common.gui;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;

import org.lwjgl.opengl.GL11;

import com.cleanroommc.modularui.api.IPanelHandler;
import com.cleanroommc.modularui.api.drawable.IDrawable;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.drawable.UITexture;
import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.ModularScreen;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.screen.viewport.GuiContext;
import com.cleanroommc.modularui.theme.WidgetTheme;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.value.sync.BooleanSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widget.Widget;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.SlotGroupWidget;
import com.cleanroommc.modularui.widgets.slot.ItemSlot;
import com.cleanroommc.modularui.widgets.slot.ModularSlot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.mana.ManaStorageItem;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.SpellTier;
import industries.angelic.uraltezauber.api.spellbook.SpellBookItem;
import industries.angelic.uraltezauber.api.wand.WandData;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.api.wand.WandUpgradeData;
import industries.angelic.uraltezauber.api.wand.WandUpgradeRegistry;
import industries.angelic.uraltezauber.api.workbench.ArcaneWorkbenchItem;
import industries.angelic.uraltezauber.common.item.ItemBlankScroll;
import industries.angelic.uraltezauber.common.player.SpellDiscovery;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;
import industries.angelic.uraltezauber.common.spell.SpellTranslations;
import industries.angelic.uraltezauber.common.tile.TileEntityArcaneWorkbench;
import industries.angelic.uraltezauber.common.wand.WandProgression;
import industries.angelic.uraltezauber.common.world.SpellGlyphData;

public final class ArcaneWorkbenchGui {

    static final String BOOK_GROUP = "workbench_books";
    private static final String WAND_GROUP = "workbench_wand";
    private static final String CRYSTAL_GROUP = "workbench_crystal";
    private static final String UPGRADE_GROUP = "workbench_upgrades";
    private static final String APPLY_ACTION = "apply";
    private static final String CLEAR_ACTION = "clear";

    private static final int PANEL_WIDTH = 176;
    private static final int PANEL_HEIGHT = 220;
    private static final int INFO_TEXTURE_WIDTH = 144;
    private static final int INFO_PANEL_WIDTH = 123;
    private static final int INFO_PANEL_BORDER = 6;
    private static final int INFO_PANEL_Y_OFFSET = 8;
    private static final int WAND_X = 79;
    private static final int WAND_Y = 63;
    private static final int BOOK_RADIUS = 42;
    private static final int ANIMATION_DURATION = 20;

    private static final UITexture WORKBENCH_BACKGROUND = texture(0, 0, PANEL_WIDTH, PANEL_HEIGHT, true);
    private static final UITexture RUNE_BACKGROUND = texture(320, 0, 100, 100, true);
    private static final UITexture SPELLBIND_HALO = texture(320, 100, 156, 156, true);
    private static final UITexture BOOK_SLOT_BACKGROUND = texture(0, 220, 36, 36, true);
    private static final UITexture BOOK_SLOT_GLOW = texture(36, 220, 36, 36, true);
    private static final UITexture AUXILIARY_SLOT_GLOW = texture(420, 0, 32, 32, true);
    private static final UITexture INFO_PANEL_BOTTOM = infoTexture(214, INFO_PANEL_BORDER);
    private static final UITexture PROGRESSION_BAR_FILL = texture(176, 220, 131, 3, false);
    private static final UITexture PROGRESSION_BAR_BACKGROUND = texture(176, 223, 131, 3, false);
    private static final UITexture EMPTY_CRYSTAL_SLOT = standaloneTexture("empty_slot_crystal");
    private static final UITexture EMPTY_UPGRADE_SLOT = standaloneTexture("empty_slot_upgrade");
    private static final UITexture APPLY_BUTTON = texture(72, 220, 16, 16, true);
    private static final UITexture APPLY_BUTTON_DISABLED = texture(88, 220, 16, 16, true);
    private static final UITexture APPLY_BUTTON_HOVERED = texture(104, 220, 16, 16, true);
    private static final UITexture CLEAR_BUTTON = texture(72, 236, 16, 16, true);
    private static final UITexture CLEAR_BUTTON_DISABLED = texture(88, 236, 16, 16, true);
    private static final UITexture CLEAR_BUTTON_HOVERED = texture(104, 236, 16, 16, true);

    public static ModularPanel build(TileEntityArcaneWorkbench workbench, PosGuiData guiData,
        PanelSyncManager syncManager, UISettings settings) {
        settings.canInteractWith(workbench::canPlayerUse);
        syncManager.registerSlotGroup(WAND_GROUP, 1, 10);
        syncManager.registerSlotGroup(CRYSTAL_GROUP, 1, 15);
        syncManager.registerSlotGroup(BOOK_GROUP, TileEntityArcaneWorkbench.BOOK_SLOT_COUNT, 20);
        syncManager.registerSlotGroup(UPGRADE_GROUP, 1, 12);
        syncManager.bindPlayerInventory(guiData.getPlayer());

        syncManager
            .registerServerSyncedAction(APPLY_ACTION, packet -> workbench.applyWorkbenchItem(guiData.getPlayer()));
        syncManager.registerServerSyncedAction(CLEAR_ACTION, packet -> workbench.clearWand(guiData.getPlayer()));

        ArcaneWorkbenchItemHandler itemHandler = workbench.getItemHandler();
        int[] animationTimer = { 0 };
        ModularPanel panel = new ModularPanel("arcane_workbench").size(PANEL_WIDTH, PANEL_HEIGHT)
            .background(new AnimatedWorkbenchBackground(() -> animationTimer[0]));
        panel.onUpdateListener(ignored -> {
            if (animationTimer[0] > 0) {
                animationTimer[0]--;
            }
        }, true);
        BooleanSyncValue wandPresent = new BooleanSyncValue(() -> hasManaEquipment(itemHandler));
        syncManager.syncValue("wand_present", wandPresent);
        IPanelHandler infoPanel = syncManager
            .syncedPanel("wand_info", true, (infoSyncManager, handler) -> buildWandInfoPanel(panel, itemHandler));
        wandPresent.changeListener(() -> updateWandInfoPanel(syncManager, wandPresent, infoPanel));
        trackWorkbenchState(syncManager, workbench, guiData);

        for (int slot = 0; slot < TileEntityArcaneWorkbench.BOOK_SLOT_COUNT; slot++) {
            int inventorySlot = TileEntityArcaneWorkbench.FIRST_BOOK_SLOT + slot;
            Widget<?> background = BOOK_SLOT_BACKGROUND.asWidget()
                .size(36)
                .overlay(
                    new FadingTexture(
                        BOOK_SLOT_GLOW,
                        () -> animationTimer[0],
                        () -> itemHandler.getStackInSlot(inventorySlot) != null),
                    new BoundSpellSlotDrawable(itemHandler, slot));
            trackBookPosition(background, itemHandler, slot, -9);
            panel.child(background);
        }
        for (int slot = 0; slot < TileEntityArcaneWorkbench.BOOK_SLOT_COUNT; slot++) {
            int spellSlot = slot;
            ItemSlot bookSlot = itemSlot(
                itemHandler,
                TileEntityArcaneWorkbench.FIRST_BOOK_SLOT + slot,
                BOOK_GROUP,
                "gui.uraltezauber.arcane_workbench.slot.spell_book",
                false);
            bookSlot.tooltipDynamic(tooltip -> {
                tooltip.addLine(IKey.lang("gui.uraltezauber.arcane_workbench.slot.spell_book"));
                String boundSpell = boundSpellTooltip(itemHandler, spellSlot);
                if (!boundSpell.isEmpty()) {
                    tooltip.addLine(IKey.str(boundSpell));
                }
            })
                .tooltipAutoUpdate(true);
            trackBookPosition(bookSlot, itemHandler, slot, 0);
            panel.child(bookSlot);
        }

        panel.child(
            new FadingTexture(
                AUXILIARY_SLOT_GLOW,
                () -> animationTimer[0],
                () -> itemHandler.getStackInSlot(TileEntityArcaneWorkbench.CRYSTAL_SLOT) != null).asWidget()
                    .pos(5, 93)
                    .size(32));
        panel.child(
            itemSlot(
                itemHandler,
                TileEntityArcaneWorkbench.CRYSTAL_SLOT,
                CRYSTAL_GROUP,
                "gui.uraltezauber.arcane_workbench.slot.crystal",
                false).background(EMPTY_CRYSTAL_SLOT)
                    .pos(12, 100));
        panel.child(
            itemSlot(
                itemHandler,
                TileEntityArcaneWorkbench.WAND_SLOT,
                WAND_GROUP,
                "gui.uraltezauber.arcane_workbench.slot.centre",
                false).pos(WAND_X, WAND_Y));
        panel.child(
            new FadingTexture(
                AUXILIARY_SLOT_GLOW,
                () -> animationTimer[0],
                () -> itemHandler.getStackInSlot(TileEntityArcaneWorkbench.UPGRADE_SLOT) != null).asWidget()
                    .pos(139, 9)
                    .size(32));
        panel.child(
            itemSlot(
                itemHandler,
                TileEntityArcaneWorkbench.UPGRADE_SLOT,
                UPGRADE_GROUP,
                "gui.uraltezauber.arcane_workbench.slot.upgrade",
                false).background(EMPTY_UPGRADE_SLOT)
                    .pos(146, 16));

        ButtonWidget<?> applyButton = actionButton(
            syncManager,
            APPLY_ACTION,
            "gui.uraltezauber.arcane_workbench.apply",
            () -> canApply(itemHandler),
            APPLY_BUTTON,
            APPLY_BUTTON_HOVERED,
            () -> triggerAnimation(animationTimer, 1.0f)).pos(152, 113);
        trackButtonState(
            applyButton,
            () -> canApply(itemHandler),
            APPLY_BUTTON,
            APPLY_BUTTON_DISABLED,
            APPLY_BUTTON_HOVERED);
        panel.child(applyButton);
        ButtonWidget<?> clearButton = actionButton(
            syncManager,
            CLEAR_ACTION,
            "gui.uraltezauber.arcane_workbench.clear",
            () -> hasWand(itemHandler),
            CLEAR_BUTTON,
            CLEAR_BUTTON_HOVERED,
            () -> triggerAnimation(animationTimer, 0.8f)).pos(152, 94);
        trackButtonState(
            clearButton,
            () -> hasWand(itemHandler),
            CLEAR_BUTTON,
            CLEAR_BUTTON_DISABLED,
            CLEAR_BUTTON_HOVERED);
        panel.child(clearButton);
        panel.child(
            IKey.lang("container.uraltezauber.arcane_workbench")
                .asWidget()
                .pos(7, 6)
                .size(162, 10));
        panel.child(
            IKey.lang("container.inventory")
                .asWidget()
                .pos(7, 126)
                .size(162, 10));
        panel.child(SlotGroupWidget.playerInventory(7, true, (index, slot) -> slot.background(IDrawable.NONE)));
        return panel;
    }

    @SideOnly(Side.CLIENT)
    public static ModularScreen createScreen(ModularPanel panel) {
        return new ModularScreen(UralteZauber.MODID, panel);
    }

    private static ItemSlot itemSlot(ArcaneWorkbenchItemHandler itemHandler, int slot, String group, String tooltipKey,
        boolean reserved) {
        ModularSlot modularSlot = new ModularSlot(itemHandler, slot).slotGroup(group)
            .canDragInto(false);
        if (reserved) {
            modularSlot.canPut(false);
        }
        ItemSlot itemSlot = new ItemSlot().slot(modularSlot)
            .background(IDrawable.NONE);
        itemSlot.tooltip()
            .addLine(IKey.lang(tooltipKey));
        return itemSlot;
    }

    private static ButtonWidget<?> actionButton(PanelSyncManager syncManager, String action, String tooltipKey,
        BooleanSupplier active, UITexture normal, UITexture hovered, Runnable feedback) {
        ButtonWidget<?> button = new ButtonWidget<>().size(16)
            .background(normal)
            .hoverBackground(hovered)
            .clickSound(feedback)
            .onMousePressed(mouseButton -> {
                if (mouseButton != 0 || !active.getAsBoolean()) {
                    return false;
                }
                syncManager.callSyncedAction(action);
                return true;
            });
        button.tooltip()
            .addLine(IKey.lang(tooltipKey));
        return button;
    }

    private static void triggerAnimation(int[] animationTimer, float pitch) {
        animationTimer[0] = ANIMATION_DURATION;
        UralteZauber.proxy.playWorkbenchFeedback(pitch);
    }

    private static void trackBookPosition(Widget<?> widget, ArcaneWorkbenchItemHandler itemHandler, int slot,
        int offset) {
        int[] previousLayoutCount = { -1 };
        updateBookPosition(widget, itemHandler, slot, offset, previousLayoutCount);
        widget.onUpdateListener(
            ignored -> updateBookPosition(widget, itemHandler, slot, offset, previousLayoutCount),
            true);
    }

    private static void updateBookPosition(Widget<?> widget, ArcaneWorkbenchItemHandler itemHandler, int slot,
        int offset, int[] previousLayoutCount) {
        int layoutCount = bookLayoutCount(itemHandler);
        boolean enabled = slot < layoutCount;
        widget.setEnabled(enabled);
        if (!enabled || previousLayoutCount[0] == layoutCount) {
            return;
        }
        previousLayoutCount[0] = layoutCount;
        double angle = slot * Math.PI * 2 / layoutCount;
        int x = WAND_X + Math.round((float) (BOOK_RADIUS * Math.sin(angle)));
        int y = WAND_Y + Math.round((float) (-BOOK_RADIUS * Math.cos(angle)));
        widget.pos(x + offset, y + offset);
        widget.scheduleResize();
    }

    private static int bookLayoutCount(ArcaneWorkbenchItemHandler itemHandler) {
        ItemStack centreStack = itemHandler.getStackInSlot(TileEntityArcaneWorkbench.CENTER_SLOT);
        if (centreStack == null || !(centreStack.getItem() instanceof ArcaneWorkbenchItem workbenchItem)) {
            return 0;
        }
        return Math.max(
            0,
            Math.min(TileEntityArcaneWorkbench.BOOK_SLOT_COUNT, workbenchItem.getWorkbenchSpellSlotCount(centreStack)));
    }

    private static int boundSpellCount(ArcaneWorkbenchItemHandler itemHandler) {
        ItemStack centre = itemHandler.getStackInSlot(TileEntityArcaneWorkbench.CENTER_SLOT);
        return centre != null && centre.getItem() instanceof WandItem wand
            ? Math.min(TileEntityArcaneWorkbench.BOOK_SLOT_COUNT, wand.getSpellSlotCount(centre))
            : 0;
    }

    private static void trackButtonState(ButtonWidget<?> button, BooleanSupplier active, UITexture normal,
        UITexture disabled, UITexture hovered) {
        updateButtonState(button, active, normal, disabled, hovered);
        button.onUpdateListener(ignored -> updateButtonState(button, active, normal, disabled, hovered), true);
    }

    private static void updateButtonState(ButtonWidget<?> button, BooleanSupplier active, UITexture normal,
        UITexture disabled, UITexture hovered) {
        boolean enabled = active.getAsBoolean();
        button.background(enabled ? normal : disabled);
        button.hoverBackground(enabled ? hovered : disabled);
    }

    private static void updateWandInfoPanel(PanelSyncManager syncManager, BooleanSyncValue wandPresent,
        IPanelHandler infoPanel) {
        if (!syncManager.isClient()) {
            return;
        }
        if (wandPresent.getBoolValue() && !infoPanel.isPanelOpen()) {
            infoPanel.openPanel();
        } else if (!wandPresent.getBoolValue() && infoPanel.isPanelOpen()) {
            infoPanel.closePanel();
        }
    }

    private static void trackWorkbenchState(PanelSyncManager syncManager, TileEntityArcaneWorkbench workbench,
        PosGuiData guiData) {
        syncManager.onServerTick(() -> workbench.returnInactiveBooks(guiData.getPlayer()));
    }

    private static ModularPanel buildWandInfoPanel(ModularPanel parent, ArcaneWorkbenchItemHandler itemHandler) {
        int spellSlots = boundSpellCount(itemHandler);
        int panelHeight = hasWand(itemHandler) ? 59 + spellSlots * 10 : 48;
        ModularPanel info = new ModularPanel("wand_info").size(INFO_PANEL_WIDTH, panelHeight)
            .relative(parent)
            .leftRel(1)
            .top(INFO_PANEL_Y_OFFSET)
            .background(IDrawable.NONE);
        Widget<?> body = infoTexture(0, panelHeight - INFO_PANEL_BORDER).asWidget()
            .pos(0, 0)
            .size(INFO_PANEL_WIDTH, panelHeight - INFO_PANEL_BORDER);
        Widget<?> bottom = INFO_PANEL_BOTTOM.asWidget()
            .pos(0, panelHeight - INFO_PANEL_BORDER)
            .size(INFO_PANEL_WIDTH, INFO_PANEL_BORDER);
        info.child(body);
        info.child(bottom);
        info.child(
            IKey.dynamic(() -> wandDisplayName(itemHandler))
                .style(EnumChatFormatting.WHITE)
                .asWidget()
                .shadow(true)
                .pos(INFO_PANEL_BORDER, 6)
                .size(INFO_PANEL_WIDTH - 2 * INFO_PANEL_BORDER, 9));
        info.child(
            IKey.lang("container.uraltezauber.arcane_workbench.mana", () -> wandManaArguments(itemHandler))
                .style(EnumChatFormatting.BLUE)
                .asWidget()
                .shadow(true)
                .pos(INFO_PANEL_BORDER, 20)
                .size(INFO_PANEL_WIDTH - 2 * INFO_PANEL_BORDER, 9));
        info.child(
            IKey.dynamic(() -> wandTierName(itemHandler))
                .style(EnumChatFormatting.WHITE)
                .asWidget()
                .shadow(true)
                .pos(INFO_PANEL_BORDER, 34)
                .size((INFO_PANEL_WIDTH - 2 * INFO_PANEL_BORDER) / 2, 9));
        info.child(
            IKey.dynamic(() -> nextWandTierName(itemHandler))
                .style(EnumChatFormatting.DARK_GRAY)
                .asWidget()
                .shadow(true)
                .textAlign(Alignment.CenterRight)
                .pos(INFO_PANEL_WIDTH / 2, 34)
                .size(INFO_PANEL_WIDTH / 2 - INFO_PANEL_BORDER, 9));
        info.child(
            new ProgressionBarDrawable(itemHandler).asWidget()
                .pos(INFO_PANEL_BORDER, 45)
                .size(INFO_PANEL_WIDTH - 2 * INFO_PANEL_BORDER, 3));
        for (int slot = 0; slot < TileEntityArcaneWorkbench.BOOK_SLOT_COUNT; slot++) {
            int spellSlot = slot;
            Widget<?> icon = new ElementIconDrawable(itemHandler, spellSlot).asWidget()
                .pos(INFO_PANEL_BORDER, 53 + slot * 10)
                .size(8);
            Widget<?> text = new SpellTextDrawable(itemHandler, spellSlot).asWidget()
                .pos(INFO_PANEL_BORDER + 12, 53 + slot * 10)
                .size(INFO_PANEL_WIDTH - 2 * INFO_PANEL_BORDER - 12, 9);
            trackInfoSpellSlot(icon, itemHandler, spellSlot);
            trackInfoSpellSlot(text, itemHandler, spellSlot);
            info.child(icon);
            info.child(text);
        }
        Widget<?> upgradeHeading = IKey.lang("container.uraltezauber.arcane_workbench.upgrades")
            .style(EnumChatFormatting.WHITE)
            .asWidget()
            .shadow(true)
            .size(INFO_PANEL_WIDTH - 2 * INFO_PANEL_BORDER, 9);
        info.child(upgradeHeading);
        for (ResourceLocation upgradeId : WandUpgradeRegistry.values()) {
            Widget<?> upgradeIcon = new UpgradeIconDrawable(itemHandler, upgradeId).asWidget()
                .size(16);
            upgradeIcon.tooltipDynamic(
                tooltip -> tooltip.addLine(IKey.dynamic(() -> installedUpgradeTooltip(itemHandler, upgradeId))));
            upgradeIcon.tooltipAutoUpdate(true);
            trackInfoUpgradeIcon(upgradeIcon, itemHandler, upgradeId);
            info.child(upgradeIcon);
        }
        trackInfoPanelSize(info, body, bottom, upgradeHeading, itemHandler);
        return info;
    }

    private static void trackInfoSpellSlot(Widget<?> widget, ArcaneWorkbenchItemHandler itemHandler, int slot) {
        widget.setEnabled(slot < boundSpellCount(itemHandler));
        widget.onUpdateListener(ignored -> widget.setEnabled(slot < boundSpellCount(itemHandler)), true);
    }

    private static void trackInfoPanelSize(ModularPanel info, Widget<?> body, Widget<?> bottom,
        Widget<?> upgradeHeading, ArcaneWorkbenchItemHandler itemHandler) {
        int[] previousLayout = { -1, -1 };
        Runnable update = () -> {
            int slots = boundSpellCount(itemHandler);
            int upgradeRows = upgradeRows(itemHandler);
            if (slots == previousLayout[0] && upgradeRows == previousLayout[1]) {
                return;
            }
            previousLayout[0] = slots;
            previousLayout[1] = upgradeRows;
            int upgradeHeight = upgradeRows == 0 ? 0 : 14 + upgradeRows * 18;
            int height = hasWand(itemHandler) ? 59 + slots * 10 + upgradeHeight : 48;
            info.size(INFO_PANEL_WIDTH, height);
            body.size(INFO_PANEL_WIDTH, height - INFO_PANEL_BORDER);
            bottom.pos(0, height - INFO_PANEL_BORDER);
            upgradeHeading.setEnabled(upgradeRows > 0);
            upgradeHeading.pos(INFO_PANEL_BORDER, 55 + slots * 10);
            info.scheduleResize();
            body.scheduleResize();
            bottom.scheduleResize();
            upgradeHeading.scheduleResize();
        };
        update.run();
        info.onUpdateListener(ignored -> update.run(), true);
    }

    private static void trackInfoUpgradeIcon(Widget<?> widget, ArcaneWorkbenchItemHandler itemHandler,
        ResourceLocation upgradeId) {
        int[] previousLayout = { Integer.MIN_VALUE, Integer.MIN_VALUE };
        Runnable update = () -> {
            int index = installedUpgradeIndex(itemHandler, upgradeId);
            int slots = Math.max(1, boundSpellCount(itemHandler));
            widget.setEnabled(index >= 0);
            if (index < 0 || index == previousLayout[0] && slots == previousLayout[1]) {
                return;
            }
            previousLayout[0] = index;
            previousLayout[1] = slots;
            int perRow = upgradesPerRow();
            widget.pos(INFO_PANEL_BORDER + index % perRow * 18, 67 + slots * 10 + index / perRow * 18);
            widget.scheduleResize();
        };
        update.run();
        widget.onUpdateListener(ignored -> update.run(), true);
    }

    private static int upgradeRows(ArcaneWorkbenchItemHandler itemHandler) {
        int upgrades = installedUpgradeCount(itemHandler);
        int perRow = upgradesPerRow();
        return upgrades == 0 ? 0 : (upgrades + perRow - 1) / perRow;
    }

    private static int upgradesPerRow() {
        return Math.max(1, (INFO_PANEL_WIDTH - 2 * INFO_PANEL_BORDER + 1) / 18);
    }

    private static int installedUpgradeCount(ArcaneWorkbenchItemHandler itemHandler) {
        int count = 0;
        for (ResourceLocation id : WandUpgradeRegistry.values()) {
            if (installedUpgradeLevel(itemHandler, id) > 0 && WandUpgradeRegistry.getDisplayStack(id) != null) {
                count++;
            }
        }
        return count;
    }

    private static int installedUpgradeIndex(ArcaneWorkbenchItemHandler itemHandler, ResourceLocation targetId) {
        int index = 0;
        for (ResourceLocation id : WandUpgradeRegistry.values()) {
            if (installedUpgradeLevel(itemHandler, id) <= 0 || WandUpgradeRegistry.getDisplayStack(id) == null) {
                continue;
            }
            if (id.equals(targetId)) {
                return index;
            }
            index++;
        }
        return -1;
    }

    private static int installedUpgradeLevel(ArcaneWorkbenchItemHandler itemHandler, ResourceLocation upgradeId) {
        ItemStack wand = itemHandler.getStackInSlot(TileEntityArcaneWorkbench.WAND_SLOT);
        if (wand == null || !(wand.getItem() instanceof WandItem)) {
            return 0;
        }
        return WandUpgradeData.getLevel(wand, upgradeId);
    }

    private static ItemStack installedUpgradeStack(ArcaneWorkbenchItemHandler itemHandler, ResourceLocation upgradeId) {
        int level = installedUpgradeLevel(itemHandler, upgradeId);
        ItemStack display = WandUpgradeRegistry.getDisplayStack(upgradeId);
        if (level <= 0 || display == null) {
            return null;
        }
        display.stackSize = level;
        return display;
    }

    private static String installedUpgradeTooltip(ArcaneWorkbenchItemHandler itemHandler, ResourceLocation upgradeId) {
        ItemStack stack = installedUpgradeStack(itemHandler, upgradeId);
        return stack == null ? ""
            : StatCollector.translateToLocalFormatted(
                "gui.uraltezauber.arcane_workbench.installed_upgrade",
                stack.getDisplayName(),
                stack.stackSize);
    }

    private static boolean hasWand(ArcaneWorkbenchItemHandler itemHandler) {
        ItemStack stack = itemHandler.getStackInSlot(TileEntityArcaneWorkbench.WAND_SLOT);
        return stack != null && stack.getItem() instanceof WandItem;
    }

    private static boolean hasManaEquipment(ArcaneWorkbenchItemHandler itemHandler) {
        ItemStack stack = itemHandler.getStackInSlot(TileEntityArcaneWorkbench.CENTER_SLOT);
        return stack != null && stack.getItem() instanceof ManaStorageItem;
    }

    private static boolean canApply(ArcaneWorkbenchItemHandler itemHandler) {
        ItemStack stack = itemHandler.getStackInSlot(TileEntityArcaneWorkbench.CENTER_SLOT);
        return stack != null && stack.getItem() instanceof ArcaneWorkbenchItem
            && (stack.getItem() instanceof ManaStorageItem || stack.getItem() instanceof ItemBlankScroll);
    }

    private static String wandDisplayName(ArcaneWorkbenchItemHandler itemHandler) {
        ItemStack stack = itemHandler.getStackInSlot(TileEntityArcaneWorkbench.WAND_SLOT);
        return stack == null ? "" : stack.getDisplayName();
    }

    private static Object[] wandManaArguments(ArcaneWorkbenchItemHandler itemHandler) {
        ItemStack stack = itemHandler.getStackInSlot(TileEntityArcaneWorkbench.WAND_SLOT);
        if (stack == null || !(stack.getItem() instanceof ManaStorageItem storage)) {
            return new Object[] { 0, 0 };
        }
        return new Object[] { storage.getMana(stack), storage.getManaCapacity(stack) };
    }

    private static String wandTierName(ArcaneWorkbenchItemHandler itemHandler) {
        ItemStack stack = itemHandler.getStackInSlot(TileEntityArcaneWorkbench.CENTER_SLOT);
        if (stack != null
            && stack.getItem() instanceof industries.angelic.uraltezauber.common.item.ItemWizardArmour armour)
            return StatCollector.translateToLocal(
                "item.uraltezauber." + armour.getArmourClass()
                    .getId() + "_armour.class");
        SpellTier tier = wandTier(itemHandler);
        return tier == null ? "" : translateTier(tier);
    }

    private static String nextWandTierName(ArcaneWorkbenchItemHandler itemHandler) {
        SpellTier tier = wandTier(itemHandler);
        if (tier == null || tier.ordinal() + 1 >= SpellTier.values().length) {
            return "";
        }
        return translateTier(SpellTier.values()[tier.ordinal() + 1]);
    }

    private static SpellTier wandTier(ArcaneWorkbenchItemHandler itemHandler) {
        ItemStack stack = itemHandler.getStackInSlot(TileEntityArcaneWorkbench.WAND_SLOT);
        return stack != null && stack.getItem() instanceof WandItem wand ? wand.getTier(stack) : null;
    }

    private static String translateTier(SpellTier tier) {
        return StatCollector.translateToLocal("tier.uraltezauber." + tier.getSerializedName());
    }

    private static String spellLine(ArcaneWorkbenchItemHandler itemHandler, int slot) {
        ResourceLocation spellId = previewSpell(itemHandler, slot);
        SpellDefinition definition = SpellDataManager.current()
            .get(spellId);
        String formatting = definition == null ? EnumChatFormatting.GRAY.toString()
            : SpellTranslations.elementFormatting(definition.getElement());
        return formatting + spellDisplayName(spellId);
    }

    private static String boundSpellTooltip(ArcaneWorkbenchItemHandler itemHandler, int slot) {
        if (itemHandler.getStackInSlot(TileEntityArcaneWorkbench.FIRST_BOOK_SLOT + slot) != null) {
            return "";
        }
        ResourceLocation spellId = boundSpell(itemHandler, slot);
        if (WandData.EMPTY_SPELL.equals(spellId) || SpellDataManager.current()
            .get(spellId) == null) {
            return "";
        }
        return StatCollector
            .translateToLocalFormatted("gui.uraltezauber.arcane_workbench.slot.bound_spell", spellDisplayName(spellId));
    }

    private static ResourceLocation previewSpell(ArcaneWorkbenchItemHandler itemHandler, int slot) {
        ItemStack book = itemHandler.getStackInSlot(TileEntityArcaneWorkbench.FIRST_BOOK_SLOT + slot);
        if (book != null && book.getItem() instanceof SpellBookItem spellBook) {
            ResourceLocation spellId = spellBook.getSpellId(book);
            if (spellId != null) {
                return spellId;
            }
        }
        return boundSpell(itemHandler, slot);
    }

    private static ResourceLocation boundSpell(ArcaneWorkbenchItemHandler itemHandler, int slot) {
        ItemStack wandStack = itemHandler.getStackInSlot(TileEntityArcaneWorkbench.WAND_SLOT);
        if (wandStack == null || !(wandStack.getItem() instanceof WandItem wand)) {
            return WandData.EMPTY_SPELL;
        }
        List<ResourceLocation> spells = WandData.getSpells(wandStack, wand.getSpellSlotCount(wandStack));
        return slot < spells.size() ? spells.get(slot) : WandData.EMPTY_SPELL;
    }

    private static boolean shouldPulse(ArcaneWorkbenchItemHandler itemHandler, int slot) {
        ItemStack book = itemHandler.getStackInSlot(TileEntityArcaneWorkbench.FIRST_BOOK_SLOT + slot);
        if (book == null || !(book.getItem() instanceof SpellBookItem spellBook)) {
            return false;
        }
        ResourceLocation bookSpell = spellBook.getSpellId(book);
        return bookSpell != null && !bookSpell.equals(boundSpell(itemHandler, slot));
    }

    @SideOnly(Side.CLIENT)
    private static float spellEntryAlpha(ArcaneWorkbenchItemHandler itemHandler, int slot, float partialTicks) {
        if (!shouldPulse(itemHandler, slot)) {
            return 1;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        float ticks = minecraft.thePlayer == null ? 0 : minecraft.thePlayer.ticksExisted;
        return (MathHelper.sin(0.2F * (ticks + partialTicks)) + 1) / 4 + 0.5F;
    }

    private static String spellDisplayName(ResourceLocation spellId) {
        if (WandData.EMPTY_SPELL.equals(spellId)
            || SpellDiscovery.isVisibleTo(UralteZauber.proxy.getClientPlayer(), spellId)) {
            return SpellTranslations.displayName(spellId);
        }
        return SpellGlyphData.getClientName(spellId);
    }

    private static UITexture texture(int x, int y, int width, int height, boolean nonOpaque) {
        UITexture.Builder builder = UITexture.builder()
            .location(UralteZauber.MODID, "gui/container/arcane_workbench")
            .imageSize(512, 512)
            .subAreaXYWH(x, y, width, height);
        if (nonOpaque) {
            builder.nonOpaque();
        }
        return builder.build();
    }

    private static UITexture infoTexture(int y, int height) {
        return UITexture.builder()
            .location(UralteZauber.MODID, "gui/container/arcane_workbench")
            .imageSize(512, 512)
            .subAreaXYWH(176, y, INFO_TEXTURE_WIDTH, height)
            .adaptable(INFO_PANEL_BORDER, 0)
            .build();
    }

    private static UITexture standaloneTexture(String path) {
        return UITexture.builder()
            .location(UralteZauber.MODID, "gui/container/" + path)
            .imageSize(16, 16)
            .nonOpaque()
            .build();
    }

    private static final class AnimatedWorkbenchBackground implements IDrawable {

        private final IntSupplier timer;

        private AnimatedWorkbenchBackground(IntSupplier timer) {
            this.timer = timer;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void draw(GuiContext context, int x, int y, int width, int height, WidgetTheme widgetTheme) {
            RUNE_BACKGROUND.draw(context, x + 38, y + 22, 100, 100, widgetTheme);
            int remaining = timer.getAsInt();
            if (remaining > 0) {
                float progress = Math.min(1, (remaining + context.getPartialTicks()) / ANIMATION_DURATION);
                float scale = (float) (1 - Math.pow(1 - progress, 1.4));
                GL11.glPushMatrix();
                GL11.glTranslatef(x + 88, y + 72, 0);
                GL11.glScalef(scale, scale, 1);
                SPELLBIND_HALO.draw(context, -78, -78, 156, 156, widgetTheme);
                GL11.glPopMatrix();
            }
            WORKBENCH_BACKGROUND.draw(context, x, y, width, height, widgetTheme);
            GL11.glColor4f(1, 1, 1, 1);
        }
    }

    private static final class FadingTexture implements IDrawable {

        private final UITexture texture;
        private final IntSupplier timer;
        private final BooleanSupplier visible;

        private FadingTexture(UITexture texture, IntSupplier timer, BooleanSupplier visible) {
            this.texture = texture;
            this.timer = timer;
            this.visible = visible;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void draw(GuiContext context, int x, int y, int width, int height, WidgetTheme widgetTheme) {
            if (!visible.getAsBoolean() || timer.getAsInt() <= 0) {
                return;
            }
            float opacity = Math.min(1, (timer.getAsInt() + context.getPartialTicks()) / ANIMATION_DURATION);
            GL11.glColor4f(1, 1, 1, opacity);
            texture.draw(x, y, width, height);
            GL11.glColor4f(1, 1, 1, 1);
        }
    }

    private static final class ProgressionBarDrawable implements IDrawable {

        private final ArcaneWorkbenchItemHandler itemHandler;

        private ProgressionBarDrawable(ArcaneWorkbenchItemHandler itemHandler) {
            this.itemHandler = itemHandler;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void draw(GuiContext context, int x, int y, int width, int height, WidgetTheme widgetTheme) {
            PROGRESSION_BAR_BACKGROUND.draw(context, x, y, width, height, widgetTheme);
            ItemStack stack = itemHandler.getStackInSlot(TileEntityArcaneWorkbench.WAND_SLOT);
            if (stack == null || !(stack.getItem() instanceof WandItem wand)) {
                return;
            }
            float fraction = WandProgression.progressFraction(stack, wand);
            int filled = Math.round(width * fraction);
            if (filled > 0) {
                PROGRESSION_BAR_FILL.drawSubArea(x, y, filled, height, 0, 0, fraction, 1, widgetTheme);
            }
        }
    }

    private static final class ElementIconDrawable implements IDrawable {

        private final ArcaneWorkbenchItemHandler itemHandler;
        private final int slot;

        private ElementIconDrawable(ArcaneWorkbenchItemHandler itemHandler, int slot) {
            this.itemHandler = itemHandler;
            this.slot = slot;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void draw(GuiContext context, int x, int y, int width, int height, WidgetTheme widgetTheme) {
            ResourceLocation spellId = previewSpell(itemHandler, slot);
            if (WandData.EMPTY_SPELL.equals(spellId)) {
                return;
            }
            SpellDefinition definition = SpellDataManager.current()
                .get(spellId);
            if (definition == null) {
                return;
            }
            // The element's symbol in its colour, as the wand HUD and the spell book show it
            float alpha = spellEntryAlpha(itemHandler, slot, context.getPartialTicks());
            industries.angelic.uraltezauber.client.gui.ElementSymbols.draw(
                industries.angelic.uraltezauber.common.magic.MagicElement.of(definition.getElement()),
                x,
                y,
                Math.min(width, height),
                1,
                alpha);
        }
    }

    private static final class SpellTextDrawable implements IDrawable {

        private final ArcaneWorkbenchItemHandler itemHandler;
        private final int slot;

        private SpellTextDrawable(ArcaneWorkbenchItemHandler itemHandler, int slot) {
            this.itemHandler = itemHandler;
            this.slot = slot;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void draw(GuiContext context, int x, int y, int width, int height, WidgetTheme widgetTheme) {
            float alpha = spellEntryAlpha(itemHandler, slot, context.getPartialTicks());
            int color = Math.round(alpha * 255) << 24 | 0xFFFFFF;
            Minecraft.getMinecraft().fontRenderer.drawStringWithShadow(spellLine(itemHandler, slot), x, y, color);
        }
    }

    private static final class UpgradeIconDrawable implements IDrawable {

        private final ArcaneWorkbenchItemHandler itemHandler;
        private final ResourceLocation upgradeId;

        private UpgradeIconDrawable(ArcaneWorkbenchItemHandler itemHandler, ResourceLocation upgradeId) {
            this.itemHandler = itemHandler;
            this.upgradeId = upgradeId;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void draw(GuiContext context, int x, int y, int width, int height, WidgetTheme widgetTheme) {
            ItemStack upgrade = installedUpgradeStack(itemHandler, upgradeId);
            if (upgrade == null) {
                return;
            }
            Minecraft minecraft = Minecraft.getMinecraft();
            boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
            boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
            try {
                GL11.glEnable(GL11.GL_DEPTH_TEST);
                RenderHelper.enableGUIStandardItemLighting();
                ItemIcons.RENDERER
                    .renderItemAndEffectIntoGUI(minecraft.fontRenderer, minecraft.getTextureManager(), upgrade, x, y);
                ItemIcons.RENDERER
                    .renderItemOverlayIntoGUI(minecraft.fontRenderer, minecraft.getTextureManager(), upgrade, x, y);
            } finally {
                RenderHelper.disableStandardItemLighting();
                setGlEnabled(GL11.GL_DEPTH_TEST, depth);
                setGlEnabled(GL11.GL_LIGHTING, lighting);
                GL11.glColor4f(1, 1, 1, 1);
            }
        }
    }

    /**
     * The item renderer, held apart so that a dedicated server, which builds the panels too but never draws them, never
     * loads it.
     */
    @SideOnly(Side.CLIENT)
    private static final class ItemIcons {

        private static final RenderItem RENDERER = new RenderItem();
    }

    private static final class BoundSpellSlotDrawable implements IDrawable {

        private final ArcaneWorkbenchItemHandler itemHandler;
        private final int slot;

        private BoundSpellSlotDrawable(ArcaneWorkbenchItemHandler itemHandler, int slot) {
            this.itemHandler = itemHandler;
            this.slot = slot;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void draw(GuiContext context, int x, int y, int width, int height, WidgetTheme widgetTheme) {
            if (itemHandler.getStackInSlot(TileEntityArcaneWorkbench.FIRST_BOOK_SLOT + slot) != null) {
                return;
            }
            ResourceLocation spellId = boundSpell(itemHandler, slot);
            if (WandData.EMPTY_SPELL.equals(spellId)) {
                return;
            }
            SpellDefinition definition = SpellDataManager.current()
                .get(spellId);
            if (definition == null) {
                return;
            }
            // A spell bound but not shown: its element's symbol, dimmed
            industries.angelic.uraltezauber.client.gui.ElementSymbols.draw(
                industries.angelic.uraltezauber.common.magic.MagicElement.of(definition.getElement()),
                x + (width - 8) / 2.0,
                y + (height - 8) / 2.0,
                8,
                0.5F,
                0.6F);
        }
    }

    private static void setGlEnabled(int capability, boolean enabled) {
        if (enabled) {
            GL11.glEnable(capability);
        } else {
            GL11.glDisable(capability);
        }
    }

    private ArcaneWorkbenchGui() {}
}
