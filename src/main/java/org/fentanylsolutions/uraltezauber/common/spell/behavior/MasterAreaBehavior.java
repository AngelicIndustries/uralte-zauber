package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.protection.SpellMovement;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellEffectStrength;

/** The four classic instantaneous area spells share targeting, not payloads. */
public final class MasterAreaBehavior implements SpellBehavior {

    public enum Kind {
        PLAGUE,
        FORESTS_CURSE,
        SHOCKWAVE,
        FONT_OF_MANA
    }

    private final Kind kind;

    public MasterAreaBehavior(Kind kind) {
        this.kind = kind;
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
    @SuppressWarnings("unchecked")
    public boolean cast(SpellCastContext context) {
        var profile = context.getProfile();
        var id = profile.getDefinition()
            .getId();
        double radius = profile.scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        if (radius <= 0 || radius > 64 || !Double.isFinite(radius)) return false;
        if (kind == Kind.FONT_OF_MANA && ModPotions.fontOfMana == null) return false;
        double x = context.hasCaster() ? context.requireCaster().posX : context.getX();
        double y = context.hasCaster() ? context.requireCaster().boundingBox.minY : context.getY();
        double z = context.hasCaster() ? context.requireCaster().posZ : context.getZ();
        List<EntityLivingBase> targets = context.getWorld()
            .getEntitiesWithinAABB(
                EntityLivingBase.class,
                AxisAlignedBB.getBoundingBox(x - radius, y - radius, z - radius, x + radius, y + radius, z + radius));
        for (EntityLivingBase target : targets) {
            if (!target.isEntityAlive() || target.getDistanceSq(x, y, z) > radius * radius) continue;
            if (kind == Kind.FONT_OF_MANA) {
                if (!(target instanceof EntityPlayer)
                    || !InvigoratingPresenceBehavior.canAffect(context.getCaster(), target)) continue;
                int duration = profile
                    .scale(BuiltInSpellProperties.EFFECT_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
                int amplifier = Math.max(
                    0,
                    Math.min(
                        255,
                        (int) (profile.getDefinition()
                            .getBaseProperties()
                            .require(BuiltInSpellProperties.EFFECT_STRENGTH)
                            + (profile.getModifiers()
                                .get(BuiltInSpellModifiers.POTENCY) - 1) * 2)));
                target.addPotionEffect(new PotionEffect(ModPotions.fontOfMana.id, duration, amplifier));
                continue;
            }
            if (!SpellDamage.canAffect(context.getOwner(), target)) continue;
            SpellDamageType type = kind == Kind.PLAGUE ? SpellDamageType.WITHER
                : kind == Kind.FORESTS_CURSE ? SpellDamageType.POISON : SpellDamageType.BLAST;
            if (SpellDamage.isImmune(type, target)) continue;
            float damage = (float) profile.scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY);
            if (kind == Kind.SHOCKWAVE) {
                if (!SpellMovement.canMove(context.getOwner(), target)) continue;
                double proximity = proximity(Math.sqrt(target.getDistanceSq(x, y, z)), radius);
                SpellDamage.attackDirect(id, context.getOwner(), target, (float) (damage * proximity), type);
                double velocity = profile.getDefinition()
                    .getBaseProperties()
                    .require(BuiltInSpellProperties.MAX_REPULSION_VELOCITY) * proximity;
                // Preserve the original position-weighted impulse, capped at
                // the network's finite velocity range for extreme JSON upgrades.
                target.motionX = Math.max(-3.9, Math.min(3.9, (target.posX - x) * velocity));
                target.motionY = Math.max(-3.9, Math.min(3.9, (target.posY + 1 - y) * velocity));
                target.motionZ = Math.max(-3.9, Math.min(3.9, (target.posZ - z) * velocity));
                target.velocityChanged = true;
                if (target instanceof EntityPlayerMP player)
                    player.playerNetServerHandler.sendPacket(new S12PacketEntityVelocity(target));
            } else {
                SpellDamage.attackDirect(id, context.getOwner(), target, damage, type);
                int duration = profile
                    .scale(BuiltInSpellProperties.EFFECT_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
                int strength = SpellEffectStrength.applyStandardBonus(
                    profile.getDefinition()
                        .getBaseProperties()
                        .require(BuiltInSpellProperties.EFFECT_STRENGTH),
                    profile.getModifiers()
                        .get(BuiltInSpellModifiers.POTENCY));
                target.addPotionEffect(
                    new PotionEffect(kind == Kind.PLAGUE ? Potion.wither.id : Potion.poison.id, duration, strength));
                if (kind == Kind.FORESTS_CURSE) {
                    target.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, duration, strength));
                    target.addPotionEffect(new PotionEffect(Potion.weakness.id, duration, strength));
                }
            }
        }
        UralteZauberNetwork.sendSpellAreaEffect(id, context.getWorld(), x, y, z, radius);
        SpellBehaviorEffects.playSound(
            context,
            "uraltezauber:spell." + id.getResourcePath(),
            kind == Kind.SHOCKWAVE ? 2 : 1,
            kind == Kind.SHOCKWAVE ? 0.5F : 1.1F);
        return true;
    }

    static double proximity(double distance, double radius) {
        return radius <= 1 ? 1 : Math.max(0, 1 - Math.max(0, distance - 1) / (radius - 1));
    }
}
