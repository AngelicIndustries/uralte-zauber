package org.fentanylsolutions.uraltezauber.api.spell.event;

import java.util.Objects;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;

import cpw.mods.fml.common.eventhandler.Cancelable;
import cpw.mods.fml.common.eventhandler.Event;

/**
 * Server-authoritative lifecycle event for a spell cast.
 *
 * <p>
 * Entity casts expose a caster and use {@link Double#NaN} for their positional
 * coordinates. Position-based casts expose a world, coordinates, and optional
 * direction instead. All event types are posted on the Forge event bus.
 * </p>
 */
public abstract class SpellCastEvent extends Event {

    private final SpellDefinition definition;
    private final SpellCastSource source;
    private final EntityLivingBase caster;
    private final World world;
    private final OwnerIdentity owner;
    private final double x;
    private final double y;
    private final double z;
    private final ForgeDirection direction;
    private SpellModifiers modifiers;

    protected SpellCastEvent(SpellCastSource source, SpellDefinition definition, EntityLivingBase caster,
        SpellModifiers modifiers) {
        this.definition = Objects.requireNonNull(definition, "definition");
        this.source = Objects.requireNonNull(source, "source");
        this.caster = Objects.requireNonNull(caster, "caster");
        this.world = caster.worldObj;
        this.owner = OwnerIdentity.of(caster);
        this.x = Double.NaN;
        this.y = Double.NaN;
        this.z = Double.NaN;
        this.direction = null;
        this.modifiers = Objects.requireNonNull(modifiers, "modifiers");
    }

    protected SpellCastEvent(SpellCastSource source, SpellDefinition definition, World world, double x, double y,
        double z, ForgeDirection direction, SpellModifiers modifiers) {
        this.definition = Objects.requireNonNull(definition, "definition");
        this.source = Objects.requireNonNull(source, "source");
        this.caster = null;
        this.world = Objects.requireNonNull(world, "world");
        this.owner = null;
        this.x = requireFinite(x, "x");
        this.y = requireFinite(y, "y");
        this.z = requireFinite(z, "z");
        this.direction = direction;
        this.modifiers = Objects.requireNonNull(modifiers, "modifiers");
    }

    protected SpellCastEvent(SpellCastSource source, SpellDefinition definition, SpellCastOrigin origin,
        SpellModifiers modifiers) {
        this.definition = Objects.requireNonNull(definition, "definition");
        this.source = Objects.requireNonNull(source, "source");
        Objects.requireNonNull(origin, "origin");
        this.caster = origin.getCaster();
        this.world = origin.getWorld();
        this.owner = origin.getOwner();
        if (origin.hasCaster()) {
            this.x = Double.NaN;
            this.y = Double.NaN;
            this.z = Double.NaN;
            this.direction = null;
        } else {
            this.x = origin.getX();
            this.y = origin.getY();
            this.z = origin.getZ();
            this.direction = origin.getCardinalDirection();
        }
        this.modifiers = Objects.requireNonNull(modifiers, "modifiers");
    }

    public SpellDefinition getDefinition() {
        return definition;
    }

    public ResourceLocation getSpellId() {
        return definition.getId();
    }

    public SpellCastSource getSource() {
        return source;
    }

    /**
     * Returns the entity caster, or {@code null} for a position-based cast.
     */
    public EntityLivingBase getCaster() {
        return caster;
    }

    public World getWorld() {
        return world;
    }

    /**
     * Returns the cast owner used for protection checks. This is only
     * {@code null} for legacy position-event constructors which predate
     * explicit ownership.
     */
    public OwnerIdentity getOwner() {
        return owner;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getZ() {
        return z;
    }

    /**
     * Returns the position-based cast direction, or {@code null} when absent.
     */
    public ForgeDirection getDirection() {
        return direction;
    }

    public SpellModifiers getModifiers() {
        return modifiers;
    }

    public ResolvedSpellProfile getProfile() {
        return ResolvedSpellProfile.resolve(definition, modifiers);
    }

    protected final void replaceModifiers(SpellModifiers modifiers) {
        this.modifiers = Objects.requireNonNull(modifiers, "modifiers");
    }

    private static double requireFinite(double value, String name) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be finite");
        }
        return value;
    }

    /**
     * Fired once before source, tier, cooldown, mana, and behavior checks.
     *
     * <p>
     * Cancelling prevents the cast without consuming resources. Add-ons may
     * replace or multiply modifiers here; the final immutable result is then
     * snapshotted for the rest of the cast.
     * </p>
     */
    @Cancelable
    public static final class Pre extends SpellCastEvent {

        public Pre(SpellCastSource source, SpellDefinition definition, EntityLivingBase caster,
            SpellModifiers modifiers) {
            super(source, definition, caster, modifiers);
        }

        public Pre(SpellCastSource source, SpellDefinition definition, World world, double x, double y, double z,
            ForgeDirection direction, SpellModifiers modifiers) {
            super(source, definition, world, x, y, z, direction, modifiers);
        }

        public Pre(SpellCastSource source, SpellDefinition definition, SpellCastOrigin origin,
            SpellModifiers modifiers) {
            super(source, definition, origin, modifiers);
        }

        public void setModifiers(SpellModifiers modifiers) {
            replaceModifiers(modifiers);
        }

        public void combineModifiers(SpellModifiers contribution) {
            replaceModifiers(getModifiers().combine(Objects.requireNonNull(contribution, "contribution")));
        }
    }

    /**
     * Fired after a successful instant cast, or after the first successful tick
     * of a continuous cast.
     */
    public static final class Post extends SpellCastEvent {

        public Post(SpellCastSource source, SpellDefinition definition, EntityLivingBase caster,
            SpellModifiers modifiers) {
            super(source, definition, caster, modifiers);
        }

        public Post(SpellCastSource source, SpellDefinition definition, World world, double x, double y, double z,
            ForgeDirection direction, SpellModifiers modifiers) {
            super(source, definition, world, x, y, z, direction, modifiers);
        }

        public Post(SpellCastSource source, SpellDefinition definition, SpellCastOrigin origin,
            SpellModifiers modifiers) {
            super(source, definition, origin, modifiers);
        }
    }

    /**
     * Fired before each continuous behavior invocation after its initial tick.
     * Cancelling interrupts the cast before that tick consumes resources.
     * Modifier changes apply to this tick only and do not alter the session
     * snapshot used by later ticks or the finish callback.
     */
    @Cancelable
    public static final class Tick extends SpellCastEvent {

        private final int count;

        public Tick(SpellCastSource source, SpellDefinition definition, EntityLivingBase caster,
            SpellModifiers modifiers, int count) {
            super(source, definition, caster, modifiers);
            this.count = requireNonNegative(count);
        }

        public Tick(SpellCastSource source, SpellDefinition definition, World world, double x, double y, double z,
            ForgeDirection direction, SpellModifiers modifiers, int count) {
            super(source, definition, world, x, y, z, direction, modifiers);
            this.count = requireNonNegative(count);
        }

        public Tick(SpellCastSource source, SpellDefinition definition, SpellCastOrigin origin,
            SpellModifiers modifiers, int count) {
            super(source, definition, origin, modifiers);
            this.count = requireNonNegative(count);
        }

        public int getCount() {
            return count;
        }

        public void setModifiers(SpellModifiers modifiers) {
            replaceModifiers(modifiers);
        }

        public void combineModifiers(SpellModifiers contribution) {
            replaceModifiers(getModifiers().combine(Objects.requireNonNull(contribution, "contribution")));
        }
    }

    /**
     * Fired when a continuous cast with at least one successful tick ends,
     * immediately before the behavior's finish callback.
     */
    public static final class Finish extends SpellCastEvent {

        private final int count;

        public Finish(SpellCastSource source, SpellDefinition definition, EntityLivingBase caster,
            SpellModifiers modifiers, int count) {
            super(source, definition, caster, modifiers);
            this.count = requireNonNegative(count);
        }

        public Finish(SpellCastSource source, SpellDefinition definition, World world, double x, double y, double z,
            ForgeDirection direction, SpellModifiers modifiers, int count) {
            super(source, definition, world, x, y, z, direction, modifiers);
            this.count = requireNonNegative(count);
        }

        public Finish(SpellCastSource source, SpellDefinition definition, SpellCastOrigin origin,
            SpellModifiers modifiers, int count) {
            super(source, definition, origin, modifiers);
            this.count = requireNonNegative(count);
        }

        public int getCount() {
            return count;
        }
    }

    private static int requireNonNegative(int count) {
        if (count < 0) {
            throw new IllegalArgumentException("Continuous spell tick count must be non-negative");
        }
        return count;
    }
}
