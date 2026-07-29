package org.fentanylsolutions.uraltezauber.api;

import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.ownership.AllianceProvider;
import org.fentanylsolutions.uraltezauber.api.protection.BlockInteractionProvider;
import org.fentanylsolutions.uraltezauber.api.protection.SpellProtectionProvider;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.common.casting.SpellCasting;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamageImmunities;
import org.fentanylsolutions.uraltezauber.common.ownership.SpellRelations;
import org.fentanylsolutions.uraltezauber.common.protection.BlockInteractions;
import org.fentanylsolutions.uraltezauber.common.protection.SpellProtections;

/**
 * Stable registration entry points for add-ons and optional integrations.
 */
public final class UralteZauberAPI {

    /**
     * Registers a directional alliance provider. Provider IDs must be unique.
     */
    public static void registerAllianceProvider(ResourceLocation id, AllianceProvider provider) {
        SpellRelations.registerProvider(id, provider);
    }

    /**
     * Registers a protection provider. Every provider must allow an action for
     * that action to proceed.
     */
    public static void registerProtectionProvider(ResourceLocation id, SpellProtectionProvider provider) {
        SpellProtections.registerProvider(id, provider);
    }

    /**
     * Registers a block interaction provider. Every provider must allow an
     * interaction for that interaction to proceed.
     */
    public static void registerBlockInteractionProvider(ResourceLocation id, BlockInteractionProvider provider) {
        BlockInteractions.registerProvider(id, provider);
    }

    /**
     * Registers an executable spell behavior during pre-initialization.
     */
    public static void registerSpellBehavior(ResourceLocation id, SpellBehavior behavior) {
        SpellCasting.behaviors()
            .register(id, behavior);
    }

    /**
     * Registers one or more elemental immunities for an entity class and all
     * of its subclasses.
     */
    public static void registerSpellDamageImmunity(Class<? extends Entity> entityType, SpellDamageType... types) {
        SpellDamageImmunities.register(entityType, types);
    }

    private UralteZauberAPI() {}
}
