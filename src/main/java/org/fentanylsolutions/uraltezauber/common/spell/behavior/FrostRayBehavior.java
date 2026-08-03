package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.monster.EntityMagmaCube;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.MovingObjectPosition;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.spell.casting.ContinuousSpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.casting.RayCasting;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

/** Official continuous Frost Ray behavior. */
public final class FrostRayBehavior extends ContinuousRaySpellBehavior {

    private static final int DAMAGE_INTERVAL = 10;

    @Override
    protected boolean onEntityHit(ContinuousSpellCastContext context, SpellRayTrace trace, Entity target) {
        if (!(target instanceof EntityLivingBase living) || !SpellDamage.canAffect(context.getOwner(), living)) {
            return true;
        }

        if (living.isBurning()) {
            living.extinguish();
        }
        if (SpellDamage.isImmune(SpellDamageType.FROST, living)) {
            if (context.getCastingTick() == 1 && context.getCaster() instanceof EntityPlayer player) {
                player.addChatMessage(
                    new ChatComponentTranslation(
                        "message.uraltezauber.spell.resist",
                        living.getCommandSenderName(),
                        new ChatComponentTranslation("spell.uraltezauber.frost_ray")));
            }
            return true;
        }

        int duration = context.getProfile()
            .scale(BuiltInSpellProperties.EFFECT_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        int amplifier = context.getProfile()
            .getDefinition()
            .getBaseProperties()
            .require(BuiltInSpellProperties.EFFECT_STRENGTH);
        living.addPotionEffect(new PotionEffect(ModPotions.frost.id, duration, amplifier));

        if (isDamageTick(context.getCastingTick())) {
            float damage = (float) context.getProfile()
                .scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY);
            damage *= damageMultiplier(living);
            SpellDamage.attackDirectWithoutKnockback(
                SpellIds.FROST_RAY,
                context.getOwner(),
                living,
                damage,
                SpellDamageType.FROST);
        }
        return true;
    }

    @Override
    protected boolean onBlockHit(ContinuousSpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        return false;
    }

    @Override
    protected boolean onMiss(ContinuousSpellCastContext context, SpellRayTrace trace) {
        return true;
    }

    @Override
    protected void afterSuccessfulTick(ContinuousSpellCastContext context, SpellRayTrace trace) {
        UralteZauberNetwork.sendSpellRayEffect(
            SpellIds.FROST_RAY,
            RayCasting.visualTrace(context.getOrigin(), trace),
            context.getCaster(),
            context.getWorld().provider.dimensionId);
    }

    static boolean isDamageTick(int castingTick) {
        return castingTick % DAMAGE_INTERVAL == 0;
    }

    static float damageMultiplier(EntityLivingBase target) {
        return target instanceof EntityBlaze || target instanceof EntityMagmaCube ? 2 : 1;
    }
}
