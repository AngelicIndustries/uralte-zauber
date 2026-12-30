package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.Vec3;

import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.entity.EntityHealingAura;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.PricedSpell;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;

public final class HealingAuraBehavior implements SpellBehavior, PricedSpell {

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return SpellBehaviorEffects.supportsDirectedCast(origin, source);
    }

    @Override
    public Price price(EntityPlayer caster, SpellDefinition definition, ChannelProfile profile, int notch) {
        SpellCastContext context = RaySpellBehavior.lookAhead(caster, definition, profile, notch);
        double radius = context.getProfile()
            .scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        Vec3 at = Vec3.createVectorHelper(caster.posX, caster.boundingBox.minY, caster.posZ);
        return AreaPlacement.occupied(context, EntityHealingAura.class, at, radius, 1)
            ? Price.refused("message.uraltezauber.cast.occupied")
            : Price.DIAL;
    }

    @Override
    public boolean cast(SpellCastContext context) {
        double radius = context.getProfile()
            .scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        int duration = context.getProfile()
            .scale(BuiltInSpellProperties.DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        float damage = (float) context.getProfile()
            .scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY);
        float health = (float) context.getProfile()
            .scale(BuiltInSpellProperties.HEALTH, BuiltInSpellModifiers.POTENCY);
        if (radius <= 0 || radius > 64
            || duration <= 0
            || !Double.isFinite(radius)
            || !Float.isFinite(damage)
            || !Float.isFinite(health)) return false;
        EntityHealingAura aura = new EntityHealingAura(context.getWorld());
        aura.initialize(
            context.getOwner(),
            context.hasCaster() ? context.requireCaster().posX : context.getX(),
            context.hasCaster() ? context.requireCaster().boundingBox.minY : context.getY(),
            context.hasCaster() ? context.requireCaster().posZ : context.getZ(),
            duration,
            radius,
            damage,
            health);
        if (industries.angelic.uraltezauber.common.entity.EntityMagicConstruct.anyStanding(
            context.getWorld()
                .getEntitiesWithinAABB(EntityHealingAura.class, aura.boundingBox)))
            return false;
        if (!context.getWorld()
            .spawnEntityInWorld(aura)) return false;
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell.healing_aura", 1, 1);
        return true;
    }
}
