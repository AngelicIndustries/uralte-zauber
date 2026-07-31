package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import java.util.ArrayList;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

/**
 * Mirrors Wizardry 4.3.12's milk-curative filtering instead of indiscriminately
 * clearing every active potion effect.
 */
public final class CureEffectsBehavior implements SpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.heal";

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
        ItemStack milk = new ItemStack(Items.milk_bucket);
        boolean removed = false;
        for (PotionEffect effect : new ArrayList<PotionEffect>(caster.getActivePotionEffects())) {
            if (effect.isCurativeItem(milk)) {
                caster.removePotionEffect(effect.getPotionID());
                removed = true;
            }
        }
        if (!removed) {
            return false;
        }

        UralteZauberNetwork.sendSpellEntityEffect(SpellIds.CURE_EFFECTS, caster);
        float pitch = 1.2F + 0.4F * (context.getWorld().rand.nextFloat() - 0.5F);
        SpellBehaviorEffects.playSound(context, CAST_SOUND, 0.7F, pitch);
        return true;
    }
}
