package org.fentanylsolutions.uraltezauber.api.spell;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.spell.property.SpellProperties;

public final class SpellDefinition {

    private final ResourceLocation id;
    private final ResourceLocation behaviorId;
    private final SpellCastingAction castingAction;
    private final Map<SpellAvailability, Boolean> availability;
    private final SpellTier tier;
    private final SpellElement element;
    private final SpellType type;
    private final int manaCost;
    private final int chargeUpTicks;
    private final int cooldownTicks;
    private final SpellProperties baseProperties;
    private final ChannelDefinition channel;

    public SpellDefinition(ResourceLocation id, ResourceLocation behaviorId,
        Map<SpellAvailability, Boolean> availability, SpellTier tier, SpellElement element, SpellType type,
        int manaCost, int chargeUpTicks, int cooldownTicks, SpellProperties baseProperties) {
        this(
            id,
            behaviorId,
            SpellCastingAction.NONE,
            availability,
            tier,
            element,
            type,
            manaCost,
            chargeUpTicks,
            cooldownTicks,
            baseProperties);
    }

    public SpellDefinition(ResourceLocation id, ResourceLocation behaviorId, SpellCastingAction castingAction,
        Map<SpellAvailability, Boolean> availability, SpellTier tier, SpellElement element, SpellType type,
        int manaCost, int chargeUpTicks, int cooldownTicks, SpellProperties baseProperties) {
        this(
            id,
            behaviorId,
            castingAction,
            availability,
            tier,
            element,
            type,
            manaCost,
            chargeUpTicks,
            cooldownTicks,
            baseProperties,
            null);
    }

    /** A spell channelled from its caster's reserve as {@code channel} says, or cast from wand mana without one. */
    public SpellDefinition(ResourceLocation id, ResourceLocation behaviorId, SpellCastingAction castingAction,
        Map<SpellAvailability, Boolean> availability, SpellTier tier, SpellElement element, SpellType type,
        int manaCost, int chargeUpTicks, int cooldownTicks, SpellProperties baseProperties, ChannelDefinition channel) {
        this.id = Objects.requireNonNull(id, "id");
        this.behaviorId = Objects.requireNonNull(behaviorId, "behaviorId");
        this.castingAction = Objects.requireNonNull(castingAction, "castingAction");
        this.availability = immutableAvailability(availability);
        this.tier = Objects.requireNonNull(tier, "tier");
        this.element = Objects.requireNonNull(element, "element");
        this.type = Objects.requireNonNull(type, "type");
        this.manaCost = requireNonNegative(manaCost, "manaCost");
        this.chargeUpTicks = requireNonNegative(chargeUpTicks, "chargeUpTicks");
        this.cooldownTicks = requireNonNegative(cooldownTicks, "cooldownTicks");
        this.baseProperties = Objects.requireNonNull(baseProperties, "baseProperties");
        this.channel = channel;
        if (channel != null) for (ChannelDefinition.Growth growth : channel.getGrows()) {
            if (!baseProperties.containsId(growth.getProperty())) {
                throw new IllegalArgumentException("channel grows " + growth.getProperty() + ", not a base property");
            }
        }
    }

    public ResourceLocation getId() {
        return id;
    }

    public ResourceLocation getBehaviorId() {
        return behaviorId;
    }

    public SpellCastingAction getCastingAction() {
        return castingAction;
    }

    public boolean isAvailableFrom(SpellAvailability source) {
        return availability.get(Objects.requireNonNull(source, "source"));
    }

    public Map<SpellAvailability, Boolean> getAvailability() {
        return availability;
    }

    public SpellTier getTier() {
        return tier;
    }

    public SpellElement getElement() {
        return element;
    }

    public SpellType getType() {
        return type;
    }

    public int getManaCost() {
        return manaCost;
    }

    public int getChargeUpTicks() {
        return chargeUpTicks;
    }

    public int getCooldownTicks() {
        return cooldownTicks;
    }

    public SpellProperties getBaseProperties() {
        return baseProperties;
    }

    /** How the spell is channelled from its caster's reserve, or {@code null} when it is cast from wand mana. */
    public ChannelDefinition getChannel() {
        return channel;
    }

    private static Map<SpellAvailability, Boolean> immutableAvailability(Map<SpellAvailability, Boolean> availability) {
        Objects.requireNonNull(availability, "availability");
        EnumMap<SpellAvailability, Boolean> copy = new EnumMap<>(SpellAvailability.class);
        for (SpellAvailability source : SpellAvailability.values()) {
            Boolean enabled = availability.get(source);
            if (enabled == null) {
                throw new IllegalArgumentException("Missing availability value: " + source.getSerializedName());
            }
            copy.put(source, enabled);
        }
        if (copy.size() != availability.size()) {
            throw new IllegalArgumentException("Availability contains unsupported entries");
        }
        return Collections.unmodifiableMap(copy);
    }

    private static int requireNonNegative(int value, String name) {
        if (value < 0) {
            throw new IllegalArgumentException(name + " must be non-negative");
        }
        return value;
    }
}
