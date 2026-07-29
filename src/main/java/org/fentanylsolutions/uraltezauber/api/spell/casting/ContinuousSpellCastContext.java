package org.fentanylsolutions.uraltezauber.api.spell.casting;

import java.util.Objects;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;

/**
 * Immutable server-authoritative inputs for one tick of a continuous spell.
 */
public final class ContinuousSpellCastContext {

    private final EntityLivingBase caster;
    private final ResolvedSpellProfile profile;
    private final SpellCastSource source;
    private final int castingTick;

    public ContinuousSpellCastContext(EntityLivingBase caster, ResolvedSpellProfile profile, SpellCastSource source,
        int castingTick) {
        this.caster = Objects.requireNonNull(caster, "caster");
        this.profile = Objects.requireNonNull(profile, "profile");
        this.source = Objects.requireNonNull(source, "source");
        if (castingTick < 0) {
            throw new IllegalArgumentException("Continuous spell tick must be non-negative");
        }
        if (caster.worldObj == null || caster.worldObj.isRemote) {
            throw new IllegalArgumentException("Spell behaviors can only run in a server world");
        }
        this.castingTick = castingTick;
    }

    public EntityLivingBase getCaster() {
        return caster;
    }

    public World getWorld() {
        return caster.worldObj;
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
