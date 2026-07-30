package org.fentanylsolutions.uraltezauber.api.spell.casting;

import java.util.Objects;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;

/**
 * Immutable server-authoritative inputs for one tick of a continuous spell.
 */
public final class ContinuousSpellCastContext {

    private final SpellCastOrigin origin;
    private final ResolvedSpellProfile profile;
    private final SpellCastSource source;
    private final int castingTick;

    public ContinuousSpellCastContext(EntityLivingBase caster, ResolvedSpellProfile profile, SpellCastSource source,
        int castingTick) {
        this(SpellCastOrigin.entity(caster, OwnerIdentity.of(caster)), profile, source, castingTick);
    }

    public ContinuousSpellCastContext(SpellCastOrigin origin, ResolvedSpellProfile profile, SpellCastSource source,
        int castingTick) {
        this.origin = Objects.requireNonNull(origin, "origin");
        this.profile = Objects.requireNonNull(profile, "profile");
        this.source = Objects.requireNonNull(source, "source");
        if (castingTick < 0) {
            throw new IllegalArgumentException("Continuous spell tick must be non-negative");
        }
        this.castingTick = castingTick;
    }

    /**
     * Returns the living caster, or {@code null} for a position-based cast.
     */
    public EntityLivingBase getCaster() {
        return origin.getCaster();
    }

    public boolean hasCaster() {
        return origin.hasCaster();
    }

    public EntityLivingBase requireCaster() {
        return origin.requireCaster();
    }

    public SpellCastOrigin getOrigin() {
        return origin;
    }

    public OwnerIdentity getOwner() {
        return origin.getOwner();
    }

    public World getWorld() {
        return origin.getWorld();
    }

    public double getX() {
        return origin.getX();
    }

    public double getY() {
        return origin.getY();
    }

    public double getZ() {
        return origin.getZ();
    }

    public Vec3 getDirection() {
        return origin.getDirection();
    }

    public ForgeDirection getCardinalDirection() {
        return origin.getCardinalDirection();
    }

    public ResolvedSpellProfile getProfile() {
        return profile;
    }

    public SpellCastSource getSource() {
        return source;
    }

    public int getCastingTick() {
        return castingTick;
    }
}
