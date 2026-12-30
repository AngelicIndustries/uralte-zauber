package industries.angelic.uraltezauber.api.spell.casting;

import java.util.Objects;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.api.spell.ResolvedSpellProfile;

/**
 * Immutable, server-authoritative inputs for one spell behavior invocation.
 */
public final class SpellCastContext {

    private final SpellCastOrigin origin;
    private final ResolvedSpellProfile profile;
    private final SpellCastSource source;
    private final int channelNotch;

    public SpellCastContext(EntityLivingBase caster, ResolvedSpellProfile profile, SpellCastSource source) {
        this(SpellCastOrigin.entity(caster, OwnerIdentity.of(caster)), profile, source);
    }

    public SpellCastContext(SpellCastOrigin origin, ResolvedSpellProfile profile, SpellCastSource source) {
        this(origin, profile, source, 0);
    }

    public SpellCastContext(SpellCastOrigin origin, ResolvedSpellProfile profile, SpellCastSource source,
        int channelNotch) {
        this.channelNotch = channelNotch;
        this.origin = Objects.requireNonNull(origin, "origin");
        this.profile = Objects.requireNonNull(profile, "profile");
        this.source = Objects.requireNonNull(source, "source");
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

    /** The dial setting at the time of this cast. Zero for casts without a dial. */
    public int getChannelNotch() {
        return channelNotch;
    }

    public SpellCastSource getSource() {
        return source;
    }
}
