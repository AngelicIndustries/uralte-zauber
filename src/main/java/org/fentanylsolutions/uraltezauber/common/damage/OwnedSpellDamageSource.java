package org.fentanylsolutions.uraltezauber.common.damage;

import java.util.Objects;
import java.util.UUID;

import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.damage.ISpellDamageSource;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;

/**
 * Spell damage whose persistent owner is not currently loaded.
 */
final class OwnedSpellDamageSource extends DamageSource implements ISpellDamageSource {

    private final ResourceLocation spellId;
    private final UUID ownerId;
    private final SpellDamageType spellDamageType;

    OwnedSpellDamageSource(ResourceLocation spellId, UUID ownerId, SpellDamageType spellDamageType) {
        super(SpellDamage.DIRECT_DAMAGE_TYPE);
        this.spellId = Objects.requireNonNull(spellId, "spellId");
        this.ownerId = Objects.requireNonNull(ownerId, "ownerId");
        this.spellDamageType = Objects.requireNonNull(spellDamageType, "spellDamageType");
        setMagicDamage();
        if (spellDamageType == SpellDamageType.FIRE) {
            setFireDamage();
        } else if (spellDamageType == SpellDamageType.BLAST) {
            setExplosion();
        }
    }

    @Override
    public ResourceLocation getSpellId() {
        return spellId;
    }

    @Override
    public UUID getOwnerId() {
        return ownerId;
    }

    @Override
    public SpellDamageType getSpellDamageType() {
        return spellDamageType;
    }

    @Override
    public boolean isRetaliatory() {
        return false;
    }
}
