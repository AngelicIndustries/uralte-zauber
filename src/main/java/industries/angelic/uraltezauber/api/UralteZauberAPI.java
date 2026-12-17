package industries.angelic.uraltezauber.api;

import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import industries.angelic.uraltezauber.api.damage.SpellDamageType;
import industries.angelic.uraltezauber.api.metamorphosis.MetamorphosisForm;
import industries.angelic.uraltezauber.api.metamorphosis.MetamorphosisRegistry;
import industries.angelic.uraltezauber.api.ownership.AllianceProvider;
import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.api.protection.BlockInteractionProvider;
import industries.angelic.uraltezauber.api.protection.SpellProtectionProvider;
import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.api.spell.SpellTier;
import industries.angelic.uraltezauber.api.spell.casting.ContinuousSpellSessionStart;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastResult;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.SpellModifiers;
import industries.angelic.uraltezauber.api.wand.WandUpgradeRegistry;
import industries.angelic.uraltezauber.common.casting.ContinuousSpellSessions;
import industries.angelic.uraltezauber.common.casting.SpellCasting;
import industries.angelic.uraltezauber.common.damage.SpellDamageImmunities;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.ownership.SpellRelations;
import industries.angelic.uraltezauber.common.protection.BlockInteractions;
import industries.angelic.uraltezauber.common.protection.SpellProtections;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;
import industries.angelic.uraltezauber.common.wand.WandParts;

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

    /** Registers an ordered, circular set of forms for Metamorphosis. */
    public static void registerMetamorphosisCycle(ResourceLocation id, MetamorphosisForm... forms) {
        MetamorphosisRegistry.registerCycle(id, forms);
    }

    /** Registers an exact-class Metamorphosis cycle using public World constructors. */
    @SafeVarargs
    public static void registerMetamorphosisClassCycle(ResourceLocation id,
        Class<? extends EntityLivingBase>... entityTypes) {
        MetamorphosisRegistry.registerClassCycle(id, entityTypes);
    }

    /**
     * Registers a stable special wand-upgrade ID during pre-initialization.
     * The corresponding item must implement
     * {@link industries.angelic.uraltezauber.api.wand.WandUpgradeItem}.
     */
    public static void registerWandUpgrade(ResourceLocation id) {
        WandUpgradeRegistry.register(id);
    }

    /**
     * Registers an upgrade ID and the stack used to represent it in workbench
     * status displays.
     */
    public static void registerWandUpgrade(ResourceLocation id, ItemStack displayStack) {
        WandUpgradeRegistry.register(id);
        WandUpgradeRegistry.bindDisplayStack(id, displayStack);
    }

    /**
     * Returns one of Uralte Zauber's built-in wands. A {@code null} or magic
     * element selects the neutral wand for that tier.
     */
    public static Item getBuiltInWand(SpellTier tier, SpellElement element) {
        return ModItems.getWand(tier, element);
    }

    /**
     * Creates one built-in magic-crystal subtype for recipes or displays.
     */
    public static ItemStack createBuiltInMagicCrystal(SpellElement element) {
        return ModItems.MAGIC_CRYSTAL.createStack(element);
    }

    /**
     * Casts a spell from an NPC using the NPC availability rules.
     */
    public static SpellCastResult castNpcSpell(EntityLivingBase caster, ResourceLocation spellId,
        SpellModifiers modifiers) {
        return SpellCasting.castNpc(caster, spellId, modifiers);
    }

    /**
     * Runs one tick of a continuous spell, such as Life Drain, that an NPC channels. Call it each tick with a
     * rising {@code castingTick} from 0; stopping the calls ends the channel.
     */
    public static SpellCastResult castNpcSpellTick(EntityLivingBase caster, ResourceLocation spellId,
        SpellModifiers modifiers, int castingTick) {
        return SpellCasting.castNpcTick(caster, spellId, modifiers, castingTick);
    }

    /**
     * Loads the spells another mod lists in {@code assets/<domain>/spells/index.json}, each defined in
     * {@code assets/<domain>/spells/<path>.json} with an id in that domain. Call it during pre-initialization, and
     * register their behaviors with {@link #registerSpellBehavior}. Names come from the lang keys
     * {@code spell.<domain>.<path>} and {@code spell.<domain>.<path>.desc}, icons from
     * {@code <domain>:textures/spells/<path>.png}.
     */
    public static void registerSpellDomain(String domain) {
        SpellDataManager.registerDomain(domain);
    }

    /**
     * A modular wand with {@code tier}'s crystal of {@code element}, on the rod and pommel with these material ids
     * (rods: oak, spruce, blaze, emerald, amethyst, diamond; pommels: copper, iron, gold), with no spells bound.
     *
     * @throws IllegalArgumentException for an unknown rod or pommel
     */
    public static ItemStack createModularWand(SpellElement element, SpellTier tier, String rod, String pommel) {
        WandParts parts = WandParts.of(element, tier, rod, pommel);
        if (parts == null) {
            throw new IllegalArgumentException(
                "Unknown wand parts: " + element + " " + tier + " " + rod + " " + pommel);
        }
        return parts.fused();
    }

    /**
     * Casts a spell from an explicitly owned non-item origin. Wand and scroll
     * casts intentionally cannot use this entry point.
     */
    public static SpellCastResult castSpell(SpellCastOrigin origin, ResourceLocation spellId, SpellCastSource source,
        SpellModifiers modifiers) {
        return SpellCasting.castFromOrigin(origin, spellId, source, modifiers);
    }

    /**
     * Starts a finite position-based continuous cast. Its progress is persisted
     * in the origin chunk and pauses while that chunk is unloaded.
     */
    public static ContinuousSpellSessionStart startContinuousSpell(SpellCastOrigin origin, ResourceLocation spellId,
        SpellCastSource source, SpellModifiers modifiers, int durationTicks) {
        return ContinuousSpellSessions.start(origin, spellId, source, modifiers, durationTicks);
    }

    /**
     * Stops a loaded finite continuous-cast session by its stable identifier.
     *
     * @return whether an active session was found and stopped
     */
    public static boolean stopContinuousSpell(World world, UUID sessionId) {
        return ContinuousSpellSessions.stop(world, sessionId);
    }

    /**
     * Casts from an explicitly owned dispenser block. A solid block directly in
     * front prevents the cast, matching Wizardry 1.12.
     */
    public static SpellCastResult castDispenserSpell(World world, int x, int y, int z, ForgeDirection direction,
        OwnerIdentity owner, ResourceLocation spellId, SpellModifiers modifiers) {
        return SpellCasting.castDispenser(world, x, y, z, direction, owner, spellId, modifiers);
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
