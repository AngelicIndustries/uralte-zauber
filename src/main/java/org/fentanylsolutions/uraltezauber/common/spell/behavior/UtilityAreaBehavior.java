package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import java.util.List;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.effect.EnrageEffectHandler;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellEffectStrength;

public final class UtilityAreaBehavior implements SpellBehavior {

    public enum Kind {
        BLINDING_FLASH,
        ENRAGE,
        EMPOWERING_PRESENCE
    }

    private final Kind kind;

    public UtilityAreaBehavior(Kind kind) {
        this.kind = kind;
    }

    @Override
    public boolean supportsOrigin(SpellCastOrigin origin) {
        return kind != Kind.ENRAGE || origin.hasCaster();
    }

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return supportsOrigin(origin) && SpellBehaviorEffects.supportsDirectedCast(origin, source);
    }

    @Override
    @SuppressWarnings("unchecked")
    public boolean cast(SpellCastContext context) {
        if (kind == Kind.ENRAGE && !context.hasCaster()
            || kind == Kind.EMPOWERING_PRESENCE && ModPotions.empowerment == null) return false;
        var profile = context.getProfile();
        double radius = profile.scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        if (!Double.isFinite(radius) || radius <= 0 || radius > 64) return false;
        double x = context.getX(), y = context.hasCaster() ? context.requireCaster().boundingBox.minY : context.getY(),
            z = context.getZ();
        List<EntityLivingBase> targets = context.getWorld()
            .getEntitiesWithinAABB(
                EntityLivingBase.class,
                AxisAlignedBB.getBoundingBox(x - radius, y - radius, z - radius, x + radius, y + radius, z + radius));
        int duration = kind == Kind.ENRAGE ? 0
            : profile
                .scale(BuiltInSpellProperties.EFFECT_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        int amplifier = kind == Kind.EMPOWERING_PRESENCE ? SpellEffectStrength.applyStandardBonus(
            profile.getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_STRENGTH),
            profile.getModifiers()
                .get(BuiltInSpellModifiers.POTENCY))
            : 0;
        for (EntityLivingBase target : targets) {
            if (!target.isEntityAlive() || target.getDistanceSq(x, y, z) > radius * radius) continue;
            if (kind == Kind.EMPOWERING_PRESENCE) {
                // Also supports add-on NPC spellcasters using the public casting API.
                if (InvigoratingPresenceBehavior.canAffect(context.getCaster(), target))
                    target.addPotionEffect(new PotionEffect(ModPotions.empowerment.id, duration, amplifier));
            } else if (SpellDamage.canAffect(context.getOwner(), target)) {
                if (kind == Kind.BLINDING_FLASH) {
                    target.addPotionEffect(new PotionEffect(Potion.blindness.id, duration, 0));
                    org.fentanylsolutions.uraltezauber.common.effect.PotionEffectNetworkSync
                        .broadcastApplied(Potion.blindness, target);
                } else if (target instanceof EntityLiving mob) {
                    EnrageEffectHandler.enrage(mob, context.requireCaster());
                }
            }
        }
        var id = profile.getDefinition()
            .getId();
        UralteZauberNetwork.sendSpellAreaEffect(id, context.getWorld(), x, y, z, radius);
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell." + id.getResourcePath(), 1, 1.1F);
        return true;
    }

}
