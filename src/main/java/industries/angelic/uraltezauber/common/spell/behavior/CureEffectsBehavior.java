package industries.angelic.uraltezauber.common.spell.behavior;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.common.effect.HarmfulEffects;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/**
 * Mirrors Wizardry 4.3.12's milk-curative filtering instead of indiscriminately
 * clearing every active potion effect. It lifts only so many: the harmful
 * first, then the strongest, then the longest.
 */
public final class CureEffectsBehavior
    implements SpellBehavior, industries.angelic.uraltezauber.common.magic.PricedSpell {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.heal";
    static final Comparator<PotionEffect> WORST_FIRST = Comparator
        .comparing((PotionEffect effect) -> !HarmfulEffects.harmful(effect.getPotionID()))
        .thenComparing(
            Comparator.comparingInt(PotionEffect::getAmplifier)
                .reversed())
        .thenComparing(
            Comparator.comparingInt(PotionEffect::getDuration)
                .reversed());

    /** The statuses a cure would lift from this creature, in the order it lifts them. */
    @SuppressWarnings("unchecked")
    public static List<PotionEffect> curable(EntityLivingBase creature) {
        ItemStack milk = new ItemStack(Items.milk_bucket);
        List<PotionEffect> curable = new ArrayList<PotionEffect>();
        for (PotionEffect effect : (java.util.Collection<PotionEffect>) creature.getActivePotionEffects()) {
            if (effect.isCurativeItem(milk)) curable.add(effect);
        }
        curable.sort(WORST_FIRST);
        return curable;
    }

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
        EntityLivingBase caster = SpellBehaviorTargets.casterOrNearestInOriginBlock(context);
        if (caster == null) {
            return false;
        }
        List<PotionEffect> curable = curable(caster);
        int count = Math.min(
            curable.size(),
            context.getProfile()
                .base(BuiltInSpellProperties.EFFECTS_CURED));
        if (count <= 0) {
            return false;
        }
        for (PotionEffect effect : curable.subList(0, count)) caster.removePotionEffect(effect.getPotionID());

        UralteZauberNetwork.sendSpellEntityEffect(SpellIds.CURE_EFFECTS, caster);
        float pitch = 1.2F + 0.4F * (context.getWorld().rand.nextFloat() - 0.5F);
        SpellBehaviorEffects.playSound(context, CAST_SOUND, 0.7F, pitch);
        return true;
    }

    /** Nothing to cure, and nothing drawn for it. */
    @Override
    public Price price(net.minecraft.entity.player.EntityPlayer caster,
        industries.angelic.uraltezauber.api.spell.SpellDefinition definition,
        industries.angelic.uraltezauber.common.magic.ChannelProfile profile, int notch) {
        return curable(caster).isEmpty() ? Price.refused("message.uraltezauber.cast.nothing_to_cure") : Price.DIAL;
    }
}
