package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.monster.EntityMagmaCube;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.MovingObjectPosition;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.casting.RayCasting;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.protection.SpellBlockFreezing;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

public final class FreezeBehavior extends RaySpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.freeze";
    private static final float CAST_SOUND_VOLUME = 1;
    private static final float CAST_SOUND_PITCH = 1.4F;
    private static final float CAST_SOUND_PITCH_VARIATION = 0.4F;

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        if (!(target instanceof EntityLivingBase living) || !SpellDamage.canAffect(context.getCaster(), living)) {
            return false;
        }

        if (living instanceof EntityBlaze || living instanceof EntityMagmaCube) {
            float damage = (float) context.getProfile()
                .scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY);
            SpellDamage.attackDirect(
                context.getProfile()
                    .getDefinition()
                    .getId(),
                context.getCaster(),
                living,
                damage,
                SpellDamageType.FROST);
        }

        if (SpellDamage.isImmune(SpellDamageType.FROST, living)) {
            if (context.getCaster() instanceof EntityPlayer player) {
                player.addChatMessage(
                    new ChatComponentTranslation(
                        "message.uraltezauber.spell.resist",
                        living.getCommandSenderName(),
                        new ChatComponentTranslation("spell.uraltezauber.freeze")));
            }
        } else {
            int duration = context.getProfile()
                .scale(BuiltInSpellProperties.EFFECT_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
            int amplifier = context.getProfile()
                .getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_STRENGTH);
            living.addPotionEffect(new PotionEffect(ModPotions.frost.id, duration, amplifier));
        }
        if (living.isBurning()) {
            living.extinguish();
        }
        return true;
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        SpellBlockFreezing
            .freeze(context.getCaster(), context.getWorld(), hit.blockX, hit.blockY, hit.blockZ, hit.sideHit, true);
        return true;
    }

    @Override
    protected boolean hitLiquids() {
        return true;
    }

    @Override
    protected boolean ignoreUncollidables() {
        return false;
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        UralteZauberNetwork.sendSpellRayEffect(
            SpellIds.FREEZE,
            RayCasting.visualTrace(context.getCaster(), trace),
            context.getWorld().provider.dimensionId);
        float pitch = CAST_SOUND_PITCH + CAST_SOUND_PITCH_VARIATION * (context.getWorld().rand.nextFloat() - 0.5F);
        context.getWorld()
            .playSoundAtEntity(context.getCaster(), CAST_SOUND, CAST_SOUND_VOLUME, pitch);
    }
}
