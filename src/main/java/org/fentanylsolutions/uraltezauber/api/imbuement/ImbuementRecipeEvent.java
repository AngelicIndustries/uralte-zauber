package org.fentanylsolutions.uraltezauber.api.imbuement;

import java.util.UUID;

import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;

import cpw.mods.fml.common.eventhandler.Cancelable;
import cpw.mods.fml.common.eventhandler.Event;

/**
 * Server-only altar recipe hook. Inputs are defensive copies. A preview must not roll loot or
 * change the world; its result only signals recipe validity. Completion fires again with preview=false.
 * Set result to replace/add a recipe, or cancel to reject it without consuming ingredients.
 */
@Cancelable
public final class ImbuementRecipeEvent extends Event {

    public final ItemStack input;
    public final SpellElement[] elements;
    public final World world;
    public final UUID lastUser;
    public final boolean preview;
    public ItemStack result;

    public ImbuementRecipeEvent(ItemStack input, SpellElement[] elements, World world, UUID lastUser, boolean preview,
        ItemStack result) {
        this.input = input.copy();
        this.elements = elements.clone();
        this.world = world;
        this.lastUser = lastUser;
        this.preview = preview;
        this.result = result;
    }
}
