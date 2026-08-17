package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.MovingObjectPosition;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.compat.etfuturum.EtFuturumAssets;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.effect.MindControlEffectHandler;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

/** Official Advanced Necromancy ray which temporarily switches a mob's allegiance. */
public final class MindControlBehavior extends RaySpellBehavior {

    private static final String FALLBACK_CAST_SOUND = UralteZauber.MODID + ":spell.mind_control";
    private static final String FALLBACK_WOLOLO_SOUND = UralteZauber.MODID + ":spell.mind_control.wololo";
    private static final int BLUE_FLEECE = 11;
    private static final int RED_FLEECE = 14;

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        if (!(target instanceof EntityLivingBase living)) {
            return false;
        }
        if (!SpellDamage.canAffect(context.getOwner(), living)) {
            return true;
        }

        if (!(living instanceof EntityLiving creature) || !MindControlEffectHandler.canControl(creature)) {
            if (context.getCaster() instanceof EntityPlayer player) {
                player.addChatMessage(
                    new ChatComponentTranslation(
                        "message.uraltezauber.spell.resist",
                        living.getCommandSenderName(),
                        new ChatComponentTranslation("spell.uraltezauber.mind_control")));
            }
        } else {
            int duration = context.getProfile()
                .scale(BuiltInSpellProperties.EFFECT_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
            MindControlEffectHandler.setController(
                creature,
                context.requireCaster()
                    .getUniqueID());
            creature.addPotionEffect(new PotionEffect(ModPotions.mindControl.id, duration, 0));
            MindControlEffectHandler.acquireTargetOrClear(creature);
            recolorBlueSheep(context, creature);
        }

        UralteZauberNetwork.sendSpellEntityEffect(SpellIds.MIND_CONTROL, living);
        return true;
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        return false;
    }

    @Override
    protected boolean supportsNpcCast() {
        return false;
    }

    @Override
    protected boolean supportsCasterlessCast() {
        return false;
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        SpellBehaviorEffects.playSound(
            context,
            EtFuturumAssets.soundOrFallback(EtFuturumAssets.ELDER_GUARDIAN_DEATH, FALLBACK_CAST_SOUND),
            1,
            1);
    }

    private static void recolorBlueSheep(SpellCastContext context, EntityLiving creature) {
        if (!(creature instanceof EntitySheep sheep) || sheep.getFleeceColor() != BLUE_FLEECE
            || !canAlterSheep(context)) {
            return;
        }
        sheep.setFleeceColor(RED_FLEECE);
        context.getWorld()
            .playSoundAtEntity(
                context.requireCaster(),
                EtFuturumAssets.soundOrFallback(EtFuturumAssets.EVOKER_PREPARE_WOLOLO, FALLBACK_WOLOLO_SOUND),
                1,
                1);
    }

    private static boolean canAlterSheep(SpellCastContext context) {
        EntityLivingBase caster = context.requireCaster();
        if (caster instanceof EntityPlayer player) {
            return player.capabilities.allowEdit && GameplayConfig.playerBlockDamage;
        }
        return context.getWorld()
            .getGameRules()
            .getGameRuleBooleanValue("mobGriefing");
    }
}
