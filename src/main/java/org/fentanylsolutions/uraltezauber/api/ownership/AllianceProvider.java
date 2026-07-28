package org.fentanylsolutions.uraltezauber.api.ownership;

/**
 * Add-on hook for declaring directional alliances.
 */
@FunctionalInterface
public interface AllianceProvider {

    boolean isAllied(OwnerIdentity owner, OwnerIdentity target);
}
