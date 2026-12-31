package industries.angelic.uraltezauber.common.spell.behavior;

import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;

import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellIds;

public final class GroupHealBehavior
    implements SpellBehavior, industries.angelic.uraltezauber.common.magic.PricedSpell {

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return SpellBehaviorEffects.supportsDirectedCast(origin, source);
    }

    @Override
    @SuppressWarnings("unchecked")
    public boolean cast(SpellCastContext context) {
        double radius = context.getProfile()
            .scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        double health = context.getProfile()
            .scale(BuiltInSpellProperties.HEALTH, BuiltInSpellModifiers.POTENCY);
        if (!Double.isFinite(radius) || radius <= 0
            || radius > 128
            || !Double.isFinite(health)
            || health <= 0
            || health > Float.MAX_VALUE) return false;
        EntityLivingBase caster = context.getCaster();
        double x = caster == null ? context.getX() : caster.posX;
        double y = caster == null ? context.getY() : caster.posY;
        double z = caster == null ? context.getZ() : caster.posZ;
        List<EntityLivingBase> targets = context.getWorld()
            .getEntitiesWithinAABB(
                EntityLivingBase.class,
                AxisAlignedBB.getBoundingBox(x - radius, y - radius, z - radius, x + radius, y + radius, z + radius));
        boolean healed = false;
        for (EntityLivingBase target : targets) {
            if (target.getDistanceSq(x, y, z) > radius * radius
                || !InvigoratingPresenceBehavior.canAffect(caster, target)
                || target.getHealth() <= 0
                || target.getHealth() >= target.getMaxHealth()) continue;
            industries.angelic.uraltezauber.common.spell.SpellHealing.heal(target, (float) health);
            UralteZauberNetwork.sendSpellEntityEffect(SpellIds.GROUP_HEAL, target, context);
            context.getWorld()
                .playSoundAtEntity(
                    target,
                    "uraltezauber:spell.group_heal",
                    0.7F,
                    1.2F + 0.4F * (context.getWorld().rand.nextFloat() - 0.5F));
            healed = true;
        }
        return healed;
    }

    /** Nobody hurt within its ring, and nothing drawn for it. */
    @Override
    public Price price(net.minecraft.entity.player.EntityPlayer caster,
        industries.angelic.uraltezauber.api.spell.SpellDefinition definition,
        industries.angelic.uraltezauber.common.magic.ChannelProfile profile, int notch) {
        double radius = profile.area(notch);
        for (Object object : caster.worldObj
            .getEntitiesWithinAABB(EntityLivingBase.class, caster.boundingBox.expand(radius, radius, radius))) {
            EntityLivingBase target = (EntityLivingBase) object;
            if (target.getDistanceSqToEntity(caster) <= radius * radius
                && InvigoratingPresenceBehavior.canAffect(caster, target)
                && target.getHealth() > 0
                && target.getHealth() < target.getMaxHealth()) return Price.DIAL;
        }
        return Price.refused("message.uraltezauber.cast.nobody_hurt");
    }
}
