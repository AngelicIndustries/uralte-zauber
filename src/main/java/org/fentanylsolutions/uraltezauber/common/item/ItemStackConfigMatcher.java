package org.fentanylsolutions.uraltezauber.common.item;

import java.util.Locale;

import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.registry.GameRegistry;

/** Matches item stacks against 1.7 registry names with optional metadata. */
public final class ItemStackConfigMatcher {

    public static boolean matches(ItemStack stack, String[] entries) {
        if (stack == null || stack.getItem() == null || entries == null) {
            return false;
        }
        GameRegistry.UniqueIdentifier identifier = GameRegistry.findUniqueIdentifierFor(stack.getItem());
        if (identifier == null) {
            return false;
        }
        String namespace = identifier.modId.toLowerCase(Locale.ROOT);
        String path = identifier.name.toLowerCase(Locale.ROOT);
        for (String rawEntry : entries) {
            ParsedEntry entry = ParsedEntry.parse(rawEntry);
            if (entry != null && entry.matches(namespace, path, stack.getItemDamage())) {
                return true;
            }
        }
        return false;
    }

    private static final class ParsedEntry {

        private final String namespace;
        private final String path;
        private final Integer metadata;

        private ParsedEntry(String namespace, String path, Integer metadata) {
            this.namespace = namespace;
            this.path = path;
            this.metadata = metadata;
        }

        private static ParsedEntry parse(String rawEntry) {
            if (rawEntry == null) {
                return null;
            }
            String entry = rawEntry.trim()
                .toLowerCase(Locale.ROOT);
            if (entry.isEmpty()) {
                return null;
            }
            String[] parts = entry.split(":", -1);
            try {
                if (parts.length == 1 && !parts[0].isEmpty()) {
                    return new ParsedEntry("minecraft", parts[0], null);
                }
                if ((parts.length == 2 || parts.length == 3) && !parts[0].isEmpty() && !parts[1].isEmpty()) {
                    Integer metadata = parts.length == 3 && !parts[2].isEmpty() ? Integer.valueOf(parts[2]) : null;
                    return new ParsedEntry(parts[0], parts[1], metadata);
                }
            } catch (NumberFormatException ignored) {
                return null;
            }
            return null;
        }

        private boolean matches(String candidateNamespace, String candidatePath, int candidateMetadata) {
            return namespace.equals(candidateNamespace) && path.equals(candidatePath)
                && (metadata == null || metadata == candidateMetadata);
        }
    }

    private ItemStackConfigMatcher() {}
}
