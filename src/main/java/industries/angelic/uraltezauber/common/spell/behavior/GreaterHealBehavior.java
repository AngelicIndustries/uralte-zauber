package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.EntityLivingBase;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellIds;

public final class GreaterHealBehavior
    implements SpellBehavior, industries.angelic.uraltezauber.common.magic.PricedSpell {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.greater_heal";
    private static final float CAST_SOUND_VOLUME = 0.7F;
    private static final float CAST_SOUND_PITCH = 1.2F;
    private static final float CAST_SOUND_PITCH_VARIATION = 0.4F;

    @Override
    public boolean supportsOrigin(SpellCastOrigin origin) {
        return true;
    }

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return SpellBehaviorEffects.supportsDirectedCast(origin, source);
    }

    @Override
    public boolean cast(SpellCastContext context) {
        EntityLivingBase target = SpellBehaviorTargets.casterOrNearestInOriginBlock(context);
        if (target == null || target.getHealth() <= 0 || target.getHealth() >= target.getMaxHealth()) {
            return false;
        }

        float health = (float) context.getProfile()
            .scale(BuiltInSpellProperties.HEALTH, BuiltInSpellModifiers.POTENCY);
        industries.angelic.uraltezauber.common.spell.SpellHealing.heal(target, health);
        UralteZauberNetwork.sendSpellEntityEffect(SpellIds.GREATER_HEAL, target, context);

        float pitch = CAST_SOUND_PITCH + CAST_SOUND_PITCH_VARIATION * (context.getWorld().rand.nextFloat() - 0.5F);
        SpellBehaviorEffects.playSound(context, CAST_SOUND, CAST_SOUND_VOLUME, pitch);
        return true;
    }

    /** Nothing to heal at full health, and nothing drawn for it. */
    @Override
    public Price price(net.minecraft.entity.player.EntityPlayer caster,
        industries.angelic.uraltezauber.api.spell.SpellDefinition definition,
        industries.angelic.uraltezauber.common.magic.ChannelProfile profile, int notch) {
        return caster.getHealth() >= caster.getMaxHealth() ? Price.refused("message.uraltezauber.cast.unhurt")
            : Price.DIAL;
    }
}
