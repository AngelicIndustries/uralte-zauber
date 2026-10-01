package org.fentanylsolutions.uraltezauber.common.damage;

import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.boss.EntityWither;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntitySnowman;
import net.minecraft.entity.monster.EntitySpider;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.common.entity.EntityConfigMatcher;
import org.fentanylsolutions.uraltezauber.common.entity.EntityIceWraith;
import org.fentanylsolutions.uraltezauber.common.entity.EntityLightningWraith;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

/**
 * Extensible elemental immunity mapping. Registrations apply to subclasses so
 * add-ons can cover an entity family without enumerating every implementation.
 */
public final class SpellDamageImmunities {

    private static final Map<Class<? extends Entity>, EnumSet<SpellDamageType>> IMMUNITIES = new LinkedHashMap<>();

    static {
        register(EntitySnowman.class, SpellDamageType.FROST);
        register(EntityIceWraith.class, SpellDamageType.FROST);
        register(EntityLightningWraith.class, SpellDamageType.SHOCK);
        register(org.fentanylsolutions.uraltezauber.common.entity.EntityStormElemental.class, SpellDamageType.SHOCK);
    }

    public static synchronized void register(Class<? extends Entity> entityType, SpellDamageType... types) {
        Objects.requireNonNull(entityType, "entityType");
        Objects.requireNonNull(types, "types");
        EnumSet<SpellDamageType> registered = IMMUNITIES
            .computeIfAbsent(entityType, ignored -> EnumSet.noneOf(SpellDamageType.class));
        for (SpellDamageType type : types) {
            registered.add(Objects.requireNonNull(type, "type"));
        }
    }

    public static synchronized boolean isImmune(SpellDamageType type, Entity entity) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(entity, "entity");
        if (type == SpellDamageType.FIRE && entity.isImmuneToFire()) {
            return true;
        }
        if (type == SpellDamageType.WITHER && (entity instanceof EntityWither
            || entity instanceof EntitySkeleton skeleton && skeleton.getSkeletonType() == 1
            || EntityConfigMatcher.matches(entity, GameplayConfig.witherImmuneEntities))) {
            return true;
        }
        if (type == SpellDamageType.POISON && (entity instanceof EntitySpider
            || (entity instanceof EntityLivingBase living
                && living.getCreatureAttribute() == EnumCreatureAttribute.UNDEAD)
            || EntityConfigMatcher.matches(entity, GameplayConfig.poisonImmuneEntities))) {
            return true;
        }
        for (Map.Entry<Class<? extends Entity>, EnumSet<SpellDamageType>> entry : IMMUNITIES.entrySet()) {
            if (entry.getKey()
                .isInstance(entity)
                && entry.getValue()
                    .contains(type)) {
                return true;
            }
        }
        return false;
    }

    private SpellDamageImmunities() {}
}
