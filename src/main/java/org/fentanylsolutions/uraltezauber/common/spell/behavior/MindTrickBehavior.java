package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.MovingObjectPosition;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.effect.MindTrickEffectHandler;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

public final class MindTrickBehavior extends RaySpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.mind_trick";
    private static final float CAST_SOUND_VOLUME = 0.7F;
    private static final float CAST_SOUND_PITCH = 1;
    private static final float CAST_SOUND_PITCH_VARIATION = 0.4F;

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        if (!(target instanceof EntityLivingBase living) || !SpellDamage.canAffect(context.getCaster(), living)) {
            return false;
        }

        int duration = context.getProfile()
            .scale(BuiltInSpellProperties.EFFECT_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        if (living instanceof EntityPlayer) {
            living.addPotionEffect(new PotionEffect(Potion.confusion.id, duration, 0));
        } else if (living instanceof EntityLiving creature) {
            MindTrickEffectHandler.clearTargets(creature);
            creature.addPotionEffect(new PotionEffect(ModPotions.mindTrick.id, duration, 0));
        }
        UralteZauberNetwork.sendSpellEntityEffect(SpellIds.MIND_TRICK, living);
        return true;
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        return false;
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        float pitch = CAST_SOUND_PITCH + CAST_SOUND_PITCH_VARIATION * (context.getWorld().rand.nextFloat() - 0.5F);
        context.getWorld()
            .playSoundAtEntity(context.getCaster(), CAST_SOUND, CAST_SOUND_VOLUME, pitch);
    }
}
