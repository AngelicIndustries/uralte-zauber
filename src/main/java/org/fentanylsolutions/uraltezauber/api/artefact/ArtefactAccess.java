package org.fentanylsolutions.uraltezauber.api.artefact;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;

import baubles.api.BaublesApi;
import cpw.mods.fml.common.eventhandler.Event;

/**
 * Server/client-safe access to equipped Uralte Zauber artefacts.
 */
public final class ArtefactAccess {

    public static boolean isActive(EntityPlayer player, Item artefact) {
        Objects.requireNonNull(player, "player");
        if (!(Objects.requireNonNull(artefact, "artefact") instanceof ArtefactItem requested)
            || !requested.isArtefactEnabled()) {
            return false;
        }

        ArtefactCheckEvent event = new ArtefactCheckEvent(player, artefact);
        if (MinecraftForge.EVENT_BUS.post(event) || event.getResult() == Event.Result.DENY) {
            return false;
        }
        if (event.getResult() == Event.Result.ALLOW) {
            return true;
        }

        for (ItemStack stack : getActiveStacks(player, requested.getArtefactType())) {
            if (stack.getItem() == artefact) {
                return true;
            }
        }
        return false;
    }

    public static List<ItemStack> getActiveStacks(EntityPlayer player, ArtefactType... types) {
        Objects.requireNonNull(player, "player");
        IInventory baubles = BaublesApi.getBaubles(player);
        if (baubles == null) {
            return Collections.emptyList();
        }
        List<ItemStack> equipped = new ArrayList<>();
        for (int slot = 0; slot < baubles.getSizeInventory(); slot++) {
            equipped.add(baubles.getStackInSlot(slot));
        }
        return limitActiveStacks(equipped, types);
    }

    static List<ItemStack> limitActiveStacks(Iterable<ItemStack> equipped, ArtefactType... types) {
        ArtefactType[] requestedTypes = types == null || types.length == 0 ? ArtefactType.values() : types;
        Map<ArtefactType, Integer> remaining = new EnumMap<>(ArtefactType.class);
        for (ArtefactType type : requestedTypes) {
            ArtefactType checked = Objects.requireNonNull(type, "artefact type");
            remaining.put(checked, checked.getMaximumActive());
        }

        List<ItemStack> active = new ArrayList<>();
        for (ItemStack stack : Objects.requireNonNull(equipped, "equipped")) {
            if (stack == null || !(stack.getItem() instanceof ArtefactItem artefact) || !artefact.isArtefactEnabled()) {
                continue;
            }
            ArtefactType type = artefact.getArtefactType();
            Integer slotsLeft = remaining.get(type);
            if (slotsLeft != null && slotsLeft > 0) {
                active.add(stack);
                remaining.put(type, slotsLeft - 1);
            }
        }
        return Collections.unmodifiableList(active);
    }

    private ArtefactAccess() {}
}
