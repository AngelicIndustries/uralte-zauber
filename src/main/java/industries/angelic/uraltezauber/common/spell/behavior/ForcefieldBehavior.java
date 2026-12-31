package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.player.EntityPlayer;

import industries.angelic.uraltezauber.api.spell.ResolvedSpellProfile;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.entity.EntityForcefield;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.PricedSpell;
import industries.angelic.uraltezauber.common.ownership.SpellOwnership;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;

public final class ForcefieldBehavior implements SpellBehavior, PricedSpell {

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return SpellBehaviorEffects.supportsDirectedCast(origin, source);
    }

    @Override
    public boolean cast(SpellCastContext context) {
        double radius = context.getProfile()
            .scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        int duration = context.getProfile()
            .scale(BuiltInSpellProperties.DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        if (!Double.isFinite(radius) || radius <= 0 || radius > 32 || duration <= 0) return false;
        EntityForcefield field = new EntityForcefield(context.getWorld());
        field.initialize(
            context.getOwner(),
            context.hasCaster() ? context.requireCaster().posX : context.getX(),
            context.hasCaster() ? context.requireCaster().boundingBox.minY : context.getY(),
            context.hasCaster() ? context.requireCaster().posZ : context.getZ(),
            duration,
            radius,
            0,
            0);
        if (!context.getWorld()
            .getEntitiesWithinAABB(EntityForcefield.class, field.boundingBox)
            .isEmpty()
            || !context.getWorld()
                .spawnEntityInWorld(field))
            return false;
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell.forcefield", 1, 1);
        return true;
    }

    /**
     * Not where someone else's field stands, or one let go: the caster's own sustained field gives way to a new one.
     * Only the server knows which fields those are; nothing is drawn for it.
     */
    @Override
    public Price price(EntityPlayer caster, SpellDefinition definition, ChannelProfile profile, int notch) {
        if (caster.worldObj.isRemote) return Price.DIAL;
        double radius = ResolvedSpellProfile.resolve(definition, profile.modifiers(notch))
            .scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        if (!Double.isFinite(radius) || radius <= 0 || radius > 32) return Price.DIAL;
        return EntityForcefield.crowded(caster, SpellOwnership.resolve(caster), radius)
            ? Price.refused("message.uraltezauber.cast.occupied")
            : Price.DIAL;
    }
}
