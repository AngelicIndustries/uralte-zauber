package org.fentanylsolutions.uraltezauber.api.item;

/**
 * Marks a temporary item created by a conjuration spell.
 *
 * <p>
 * Conjured items are confined to player inventories, removed on death, and
 * destroyed instead of entering the world as item entities. Implementations
 * should initialise each created stack through {@link ConjuredItemData}.
 * </p>
 */
public interface ConjuredItem {
}
