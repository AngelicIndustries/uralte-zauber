package org.fentanylsolutions.uraltezauber.common.damage;

import java.util.Objects;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EntityDamageSourceIndirect;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.damage.ISpellDamageSource;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;

/** Owner-attributed magical projectile damage which names the attacking minion. */
final class MinionProjectileDamageSource extends EntityDamageSourceIndirect implements ISpellDamageSource {

    private final ResourceLocation spellId;
    private final Entity minion;
    private final UUID ownerId;
    private final SpellDamageType spellDamageType;

    MinionProjectileDamageSource(ResourceLocation spellId, Entity projectile, Entity trueSource, Entity minion,
        UUID ownerId, SpellDamageType spellDamageType) {
        super("arrow", projectile, trueSource);
        this.spellId = Objects.requireNonNull(spellId, "spellId");
        this.minion = Objects.requireNonNull(minion, "minion");
        this.ownerId = Objects.requireNonNull(ownerId, "ownerId");
        this.spellDamageType = Objects.requireNonNull(spellDamageType, "spellDamageType");
        setMagicDamage();
        setProjectile();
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

    @Override
    public IChatComponent func_151519_b(EntityLivingBase victim) {
        return new ChatComponentTranslation("death.attack.arrow", victim.func_145748_c_(), minion.func_145748_c_());
    }
}
