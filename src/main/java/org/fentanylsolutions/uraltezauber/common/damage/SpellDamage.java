package org.fentanylsolutions.uraltezauber.common.damage;

import java.util.Objects;

import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.damage.ISpellDamageSource;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.ownership.SpellOwnership;
import org.fentanylsolutions.uraltezauber.common.ownership.SpellRelations;
import org.fentanylsolutions.uraltezauber.common.protection.SpellProtections;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

public final class SpellDamage {

    public static final String DIRECT_DAMAGE_TYPE = "uraltezauber.magic";
    public static final String INDIRECT_DAMAGE_TYPE = "uraltezauber.indirectMagic";

    public static DamageSource directSource(ResourceLocation spellId, Entity caster, SpellDamageType type) {
        return directSource(spellId, caster, type, false);
    }

    public static DamageSource directSource(ResourceLocation spellId, Entity caster, SpellDamageType type,
        boolean retaliatory) {
        OwnerIdentity owner = SpellOwnership.resolve(caster);
        Entity source = owner.getEntity() == null ? caster : owner.getEntity();
        return new DirectSpellDamageSource(spellId, source, owner.getId(), type, retaliatory);
    }

    public static DamageSource indirectSource(ResourceLocation spellId, Entity immediateSource, Entity caster,
        SpellDamageType type) {
        return indirectSource(spellId, immediateSource, caster, type, false);
    }

    public static DamageSource indirectSource(ResourceLocation spellId, Entity immediateSource, Entity caster,
        SpellDamageType type, boolean retaliatory) {
        OwnerIdentity owner = SpellOwnership.resolve(caster);
        Entity trueSource = owner.getEntity() == null ? caster : owner.getEntity();
        return new IndirectSpellDamageSource(
            spellId,
            Objects.requireNonNull(immediateSource, "immediateSource"),
            trueSource,
            owner.getId(),
            type,
            retaliatory);
    }

    public static DamageSource indirectProjectileSource(ResourceLocation spellId, Entity immediateSource, Entity caster,
        SpellDamageType type) {
        return indirectSource(spellId, immediateSource, caster, type).setProjectile();
    }

    public static boolean attackDirect(ResourceLocation spellId, Entity caster, Entity target, float amount,
        SpellDamageType type) {
        return attackDirect(spellId, caster, target, amount, type, false);
    }

    public static boolean attackDirect(ResourceLocation spellId, Entity caster, Entity target, float amount,
        SpellDamageType type, boolean retaliatory) {
        OwnerIdentity owner = SpellOwnership.resolve(caster);
        Entity source = owner.getEntity() == null ? caster : owner.getEntity();
        DamageSource damage = new DirectSpellDamageSource(spellId, source, owner.getId(), type, retaliatory);
        return attack(owner, target, damage, amount);
    }

    public static boolean attackDirect(ResourceLocation spellId, OwnerIdentity owner, Entity target, float amount,
        SpellDamageType type) {
        Objects.requireNonNull(owner, "owner");
        Entity sourceEntity = owner.getEntity();
        DamageSource source = sourceEntity == null ? new OwnedSpellDamageSource(spellId, owner.getId(), type)
            : new DirectSpellDamageSource(spellId, sourceEntity, owner.getId(), type, false);
        return attack(owner, target, source, amount);
    }

    public static boolean attackDirectWithoutKnockback(ResourceLocation spellId, Entity caster, Entity target,
        float amount, SpellDamageType type) {
        OwnerIdentity owner = SpellOwnership.resolve(caster);
        return attackDirectWithoutKnockback(spellId, owner, target, amount, type);
    }

    public static boolean attackDirectWithoutKnockback(ResourceLocation spellId, OwnerIdentity owner, Entity target,
        float amount, SpellDamageType type) {
        Objects.requireNonNull(owner, "owner");
        Entity source = owner.getEntity();
        DamageSource damage = source == null ? new OwnedSpellDamageSource(spellId, owner.getId(), type)
            : new DirectSpellDamageSource(spellId, source, owner.getId(), type, false);
        double velocityX = target.motionX;
        double velocityY = target.motionY;
        double velocityZ = target.motionZ;
        boolean damaged = attack(owner, target, damage, amount);
        target.motionX = velocityX;
        target.motionY = velocityY;
        target.motionZ = velocityZ;
        return damaged;
    }

    public static boolean attackIndirect(ResourceLocation spellId, Entity immediateSource, Entity caster, Entity target,
        float amount, SpellDamageType type) {
        return attackIndirect(spellId, immediateSource, caster, target, amount, type, false);
    }

    public static boolean attackIndirect(ResourceLocation spellId, Entity immediateSource, Entity caster, Entity target,
        float amount, SpellDamageType type, boolean retaliatory) {
        OwnerIdentity owner = SpellOwnership.resolve(caster);
        Entity trueSource = owner.getEntity() == null ? caster : owner.getEntity();
        DamageSource damage = new IndirectSpellDamageSource(
            spellId,
            Objects.requireNonNull(immediateSource, "immediateSource"),
            trueSource,
            owner.getId(),
            type,
            retaliatory);
        return attack(owner, target, damage, amount);
    }

    public static boolean attackIndirect(ResourceLocation spellId, Entity immediateSource, OwnerIdentity owner,
        Entity target, float amount, SpellDamageType type) {
        Objects.requireNonNull(owner, "owner");
        Entity trueSource = owner.getEntity();
        DamageSource damage = trueSource == null ? new OwnedSpellDamageSource(spellId, owner.getId(), type)
            : new IndirectSpellDamageSource(
                spellId,
                Objects.requireNonNull(immediateSource, "immediateSource"),
                trueSource,
                owner.getId(),
                type,
                false);
        return attack(owner, target, damage, amount);
    }

    public static boolean attackIndirectWithoutKnockback(ResourceLocation spellId, Entity immediateSource,
        OwnerIdentity owner, Entity target, float amount, SpellDamageType type) {
        Objects.requireNonNull(owner, "owner");
        Entity trueSource = owner.getEntity();
        DamageSource damage = trueSource == null ? new OwnedSpellDamageSource(spellId, owner.getId(), type)
            : new IndirectSpellDamageSource(
                spellId,
                Objects.requireNonNull(immediateSource, "immediateSource"),
                trueSource,
                owner.getId(),
                type,
                false);
        double velocityX = target.motionX;
        double velocityY = target.motionY;
        double velocityZ = target.motionZ;
        boolean damaged = attack(owner, target, damage, amount);
        target.motionX = velocityX;
        target.motionY = velocityY;
        target.motionZ = velocityZ;
        return damaged;
    }

    public static boolean attackIndirectProjectile(ResourceLocation spellId, Entity immediateSource, Entity caster,
        Entity target, float amount, SpellDamageType type) {
        OwnerIdentity owner = SpellOwnership.resolve(caster);
        DamageSource damage = indirectProjectileSource(spellId, immediateSource, caster, type);
        return attack(owner, target, damage, amount);
    }

    /**
     * Applies typed projectile damage without the shared elemental-immunity
     * veto. This exists for official mechanics where immunity blocks a
     * secondary effect but deliberately does not block the direct impact.
     * Alliance and protection checks are still enforced.
     */
    public static boolean attackIndirectProjectileIgnoringImmunity(ResourceLocation spellId, Entity immediateSource,
        Entity caster, Entity target, float amount, SpellDamageType type) {
        OwnerIdentity owner = SpellOwnership.resolve(caster);
        DamageSource damage = indirectProjectileSource(spellId, immediateSource, caster, type);
        return attack(owner, target, damage, amount, false);
    }

    public static boolean attackMinionProjectile(ResourceLocation spellId, Entity immediateSource, Entity minion,
        OwnerIdentity owner, Entity target, float amount, SpellDamageType type) {
        Objects.requireNonNull(immediateSource, "immediateSource");
        Objects.requireNonNull(minion, "minion");
        Objects.requireNonNull(owner, "owner");
        Entity trueSource = owner.getEntity() == null ? minion : owner.getEntity();
        DamageSource damage = new MinionProjectileDamageSource(
            spellId,
            immediateSource,
            trueSource,
            minion,
            owner.getId(),
            type);
        return attack(owner, target, damage, amount);
    }

    public static boolean canAffect(Entity caster, Entity target) {
        return canAffect(SpellOwnership.resolve(caster), target);
    }

    public static boolean canAffect(OwnerIdentity owner, Entity target) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(target, "target");
        if (target.worldObj == null || target.worldObj.isRemote) {
            return false;
        }
        if (!GameplayConfig.allowFriendlyFire && SpellRelations.isAllied(owner, SpellOwnership.resolve(target))) {
            return false;
        }
        return SpellProtections.canDamage(owner, target);
    }

    public static boolean isImmune(SpellDamageType type, Entity target) {
        return SpellDamageImmunities.isImmune(type, target);
    }

    private static boolean attack(OwnerIdentity owner, Entity target, DamageSource source, float amount) {
        return attack(owner, target, source, amount, true);
    }

    private static boolean attack(OwnerIdentity owner, Entity target, DamageSource source, float amount,
        boolean respectImmunity) {
        Objects.requireNonNull(target, "target");
        if (target.worldObj == null || target.worldObj.isRemote
            || amount <= 0
            || Float.isNaN(amount)
            || Float.isInfinite(amount)) {
            return false;
        }
        if (respectImmunity && source instanceof ISpellDamageSource spellSource
            && isImmune(spellSource.getSpellDamageType(), target)) {
            return false;
        }
        if (!canAffect(owner, target)) {
            return false;
        }
        boolean damaged = target.attackEntityFrom(source, amount);
        if (damaged && source instanceof ISpellDamageSource spellSource
            && spellSource.getSpellDamageType() == SpellDamageType.SHOCK
            && target instanceof EntityCreeper creeper
            && !creeper.getPowered()) {
            creeper.getDataWatcher()
                .updateObject(17, Byte.valueOf((byte) 1));
        }
        return damaged;
    }

    private SpellDamage() {}
}
