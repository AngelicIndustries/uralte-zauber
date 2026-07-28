package org.fentanylsolutions.uraltezauber.common.gui;

import java.util.Locale;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.workbench.WandBindingResult;
import org.fentanylsolutions.uraltezauber.common.tile.TileEntityArcaneWorkbench;

import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.drawable.GuiTextures;
import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.ModularScreen;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.value.sync.StringSyncValue;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.SlotGroupWidget;
import com.cleanroommc.modularui.widgets.slot.ItemSlot;
import com.cleanroommc.modularui.widgets.slot.ModularSlot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class ArcaneWorkbenchGui {

    private static final String BOOK_GROUP = "workbench_books";
    private static final String WAND_GROUP = "workbench_wand";
    private static final String RESERVED_GROUP = "workbench_reserved";
    private static final String APPLY_ACTION = "apply";
    private static final String CLEAR_ACTION = "clear";
    private static final String READY_KEY = "gui.uraltezauber.arcane_workbench.result.ready";

    public static ModularPanel build(TileEntityArcaneWorkbench workbench, PosGuiData guiData,
        PanelSyncManager syncManager, UISettings settings) {
        settings.canInteractWith(workbench::canPlayerUse);
        syncManager.registerSlotGroup(WAND_GROUP, 1, 10);
        syncManager.registerSlotGroup(BOOK_GROUP, TileEntityArcaneWorkbench.BOOK_SLOT_COUNT, 20);
        syncManager.registerSlotGroup(RESERVED_GROUP, 2, false);
        syncManager.bindPlayerInventory(guiData.getPlayer());

        String[] resultKey = { READY_KEY };
        syncManager.syncValue("result", new StringSyncValue(() -> resultKey[0], value -> resultKey[0] = value));
        syncManager.registerServerSyncedAction(
            APPLY_ACTION,
            packet -> resultKey[0] = resultKey(workbench.applySpellBooks(guiData.getPlayer())));
        syncManager.registerServerSyncedAction(
            CLEAR_ACTION,
            packet -> resultKey[0] = resultKey(workbench.clearWand(guiData.getPlayer())));

        ArcaneWorkbenchItemHandler itemHandler = workbench.getItemHandler();
        ModularPanel panel = new ModularPanel("arcane_workbench").size(176, 222)
            .background(GuiTextures.MC_BACKGROUND);
        panel.child(
            IKey.lang("container.uraltezauber.arcane_workbench")
                .asWidget()
                .pos(7, 7)
                .size(162, 10));
        panel.child(
            IKey.lang("gui.uraltezauber.arcane_workbench.spell_books")
                .asWidget()
                .pos(16, 20)
                .size(144, 10));

        for (int slot = 0; slot < TileEntityArcaneWorkbench.BOOK_SLOT_COUNT; slot++) {
            panel.child(
                itemSlot(
                    itemHandler,
                    TileEntityArcaneWorkbench.FIRST_BOOK_SLOT + slot,
                    BOOK_GROUP,
                    "gui.uraltezauber.arcane_workbench.slot.spell_book",
                    false).pos(16 + slot * 18, 31));
        }

        panel.child(
            itemSlot(
                itemHandler,
                TileEntityArcaneWorkbench.CRYSTAL_SLOT,
                RESERVED_GROUP,
                "gui.uraltezauber.arcane_workbench.slot.crystal",
                true).pos(52, 57));
        panel.child(
            itemSlot(
                itemHandler,
                TileEntityArcaneWorkbench.WAND_SLOT,
                WAND_GROUP,
                "gui.uraltezauber.arcane_workbench.slot.wand",
                false).pos(79, 57));
        panel.child(
            itemSlot(
                itemHandler,
                TileEntityArcaneWorkbench.UPGRADE_SLOT,
                RESERVED_GROUP,
                "gui.uraltezauber.arcane_workbench.slot.upgrade",
                true).pos(106, 57));

        panel.child(actionButton(syncManager, APPLY_ACTION, "gui.uraltezauber.arcane_workbench.apply").pos(12, 83));
        panel.child(actionButton(syncManager, CLEAR_ACTION, "gui.uraltezauber.arcane_workbench.clear").pos(92, 83));
        panel.child(
            IKey.lang(() -> resultKey[0])
                .asWidget()
                .scale(0.75F)
                .pos(12, 106)
                .size(152, 24));
        panel.child(SlotGroupWidget.playerInventory(7, true));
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
        ItemSlot itemSlot = new ItemSlot().slot(modularSlot);
        itemSlot.tooltip()
            .addLine(IKey.lang(tooltipKey));
        return itemSlot;
    }

    private static ButtonWidget<?> actionButton(PanelSyncManager syncManager, String action, String labelKey) {
        return new ButtonWidget<>().size(72, 18)
            .overlay(IKey.lang(labelKey))
            .onMousePressed(mouseButton -> {
                if (mouseButton != 0) {
                    return false;
                }
                syncManager.callSyncedAction(action);
                return true;
            });
    }

    private static String resultKey(WandBindingResult result) {
        return "gui.uraltezauber.arcane_workbench.result." + result.getStatus()
            .name()
            .toLowerCase(Locale.ROOT);
    }

    private ArcaneWorkbenchGui() {}
}
