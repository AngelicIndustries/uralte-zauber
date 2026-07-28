package org.fentanylsolutions.uraltezauber.common.damage;

import java.util.Objects;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.util.EntityDamageSourceIndirect;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.damage.ISpellDamageSource;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;

final class IndirectSpellDamageSource extends EntityDamageSourceIndirect implements ISpellDamageSource {

    private final ResourceLocation spellId;
    private final UUID ownerId;
    private final SpellDamageType spellDamageType;
    private final boolean retaliatory;

    IndirectSpellDamageSource(ResourceLocation spellId, Entity immediateSource, Entity caster, UUID ownerId,
        SpellDamageType spellDamageType, boolean retaliatory) {
        super(SpellDamage.INDIRECT_DAMAGE_TYPE, immediateSource, caster);
        this.spellId = Objects.requireNonNull(spellId, "spellId");
        this.ownerId = Objects.requireNonNull(ownerId, "ownerId");
        this.spellDamageType = Objects.requireNonNull(spellDamageType, "spellDamageType");
        this.retaliatory = retaliatory;
        configureVanillaFlags();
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
        return retaliatory;
    }

    private void configureVanillaFlags() {
        setMagicDamage();
        if (spellDamageType == SpellDamageType.FIRE) {
            setFireDamage();
        } else if (spellDamageType == SpellDamageType.BLAST) {
            setExplosion();
        }
    }
}
