package org.fentanylsolutions.uraltezauber.api.spell.casting;

import java.util.Objects;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;

/**
 * Immutable, server-authoritative inputs for one spell behavior invocation.
 */
public final class SpellCastContext {

    private final EntityLivingBase caster;
    private final ResolvedSpellProfile profile;
    private final SpellCastSource source;

    public SpellCastContext(EntityLivingBase caster, ResolvedSpellProfile profile, SpellCastSource source) {
        this.caster = Objects.requireNonNull(caster, "caster");
        this.profile = Objects.requireNonNull(profile, "profile");
        this.source = Objects.requireNonNull(source, "source");
        if (caster.worldObj == null || caster.worldObj.isRemote) {
            throw new IllegalArgumentException("Spell behaviors can only run in a server world");
        }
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
}
