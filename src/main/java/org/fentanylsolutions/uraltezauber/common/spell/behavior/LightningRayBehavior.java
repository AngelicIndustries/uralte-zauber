package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.spell.casting.ContinuousSpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.property.SpellPropertyKey;
import org.fentanylsolutions.uraltezauber.common.casting.RayCasting;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

/** Official continuous Lightning Ray damage and visual cadence. */
public class LightningRayBehavior extends ContinuousRaySpellBehavior {

    private final ResourceLocation spellId;
    private final SpellPropertyKey<Double> damageProperty;

    public LightningRayBehavior() {
        this(SpellIds.LIGHTNING_RAY, BuiltInSpellProperties.DAMAGE);
    }

    protected LightningRayBehavior(ResourceLocation spellId, SpellPropertyKey<Double> damageProperty) {
        this.spellId = spellId;
        this.damageProperty = damageProperty;
    }

    private static final int DAMAGE_INTERVAL = 10;
    private static final int TARGET_ARC_INTERVAL = 3;
    private static final int FREE_ARC_INTERVAL = 4;
    private static final double FREE_ARC_RANGE_MULTIPLIER = 0.8;
    private static final float AIM_ASSIST = 0.6F;

    @Override
    protected boolean onEntityHit(ContinuousSpellCastContext context, SpellRayTrace trace, Entity target) {
        if (!(target instanceof EntityLivingBase living)) {
            return true;
        }
        if (!SpellDamage.canAffect(context.getOwner(), living)) {
            return true;
        }
        if (SpellDamage.isImmune(SpellDamageType.SHOCK, living)) {
            if (context.getCastingTick() == 1 && context.getCaster() instanceof EntityPlayer player) {
                player.addChatMessage(
                    new ChatComponentTranslation(
                        "message.uraltezauber.spell.resist",
                        living.getCommandSenderName(),
                        new ChatComponentTranslation("spell.uraltezauber." + spellId.getResourcePath())));
            }
        } else if (isDamageTick(context.getCastingTick())) {
            float damage = (float) context.getProfile()
                .scale(damageProperty, BuiltInSpellModifiers.POTENCY);
            SpellDamage
                .attackDirectWithoutKnockback(spellId, context.getOwner(), living, damage, SpellDamageType.SHOCK);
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
    protected float aimAssist() {
        return AIM_ASSIST;
    }

    @Override
    protected void afterSuccessfulTick(ContinuousSpellCastContext context, SpellRayTrace trace) {
        MovingObjectPosition hit = trace.getHit();
        if (hit != null && hit.entityHit instanceof EntityLivingBase target) {
            UralteZauberNetwork.sendSpellEntityEffect(SpellIds.LIGHTNING_RAY, target);
            if (isTargetArcTick(context.getCastingTick())) {
                UralteZauberNetwork.sendSpellRayEffect(
                    spellId,
                    RayCasting.visualTrace(context.getOrigin(), trace),
                    context.getCaster(),
                    context.getWorld().provider.dimensionId);
            }
        } else if (isFreeArcTick(context.getCastingTick())) {
            double range = context.getProfile()
                .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
            UralteZauberNetwork.sendSpellRayEffect(
                spellId,
                freeVisualTrace(context, trace, range * FREE_ARC_RANGE_MULTIPLIER),
                context.getCaster(),
                context.getWorld().provider.dimensionId);
        }
    }

    static boolean isDamageTick(int castingTick) {
        return castingTick % DAMAGE_INTERVAL == 0;
    }

    static boolean isTargetArcTick(int castingTick) {
        return castingTick % TARGET_ARC_INTERVAL == 0;
    }

    static boolean isFreeArcTick(int castingTick) {
        return castingTick % FREE_ARC_INTERVAL == 0;
    }

    static double freeArcRange(double range) {
        return range * FREE_ARC_RANGE_MULTIPLIER;
    }

    private static SpellRayTrace freeVisualTrace(ContinuousSpellCastContext context, SpellRayTrace trace,
        double distance) {
        Vec3 origin = trace.getOrigin();
        if (context.getCaster() != null) {
            origin = RayCasting.visualOrigin(context.getCaster());
        }
        return new SpellRayTrace(origin, trace.getDirection(), null, distance);
    }
}
