package org.fentanylsolutions.uraltezauber.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.player.EntityPlayer;

/**
 * Matches entities against user-facing 1.7 entity names or fully qualified
 * Java class names.
 */
public final class EntityConfigMatcher {

    private static final String PLAYER_ENTITY_NAME = "Player";

    private EntityConfigMatcher() {}

    public static boolean matches(Entity entity, String[] entries) {
        if (entity == null) {
            return false;
        }
        String entityName = entity instanceof EntityPlayer ? PLAYER_ENTITY_NAME : EntityList.getEntityString(entity);
        return matches(entityName, entity.getClass(), entries);
    }

    static boolean matches(String entityName, Class<?> entityClass, String[] entries) {
        if (entityClass == null || entries == null) {
            return false;
        }
        for (String rawEntry : entries) {
            if (rawEntry == null) {
                continue;
            }
            String entry = rawEntry.trim();
            if (entry.isEmpty()) {
                continue;
            }
            if (entry.equals(entityName) || matchesClassName(entityClass, entry)) {
                return true;
            }
        }
        return false;
    }

    private static boolean matchesClassName(Class<?> entityClass, String configuredClassName) {
        for (Class<?> candidate = entityClass; candidate != null; candidate = candidate.getSuperclass()) {
            if (configuredClassName.equals(candidate.getName())
                || configuredClassName.equals(candidate.getCanonicalName())
                || matchesInterfaceName(candidate.getInterfaces(), configuredClassName)) {
                return true;
            }
        }
        return false;
    }

    private static boolean matchesInterfaceName(Class<?>[] interfaces, String configuredClassName) {
        for (Class<?> candidate : interfaces) {
            if (configuredClassName.equals(candidate.getName())
                || configuredClassName.equals(candidate.getCanonicalName())
                || matchesInterfaceName(candidate.getInterfaces(), configuredClassName)) {
                return true;
            }
        }
        return false;
    }
}
