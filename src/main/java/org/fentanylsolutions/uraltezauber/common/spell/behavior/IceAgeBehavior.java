package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.protection.SpellBlockFreezing;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.common.statue.FrozenEntityState;

public final class IceAgeBehavior implements SpellBehavior {

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return SpellBehaviorEffects.supportsDirectedCast(origin, source);
    }

    @Override
    @SuppressWarnings("unchecked")
    public boolean cast(SpellCastContext context) {
        double radius = context.getProfile()
            .scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        if (!Double.isFinite(radius) || radius <= 0 || radius > 32) return false;
        int freeze = context.getProfile()
            .scale(BuiltInSpellProperties.FREEZE_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        int duration = context.getProfile()
            .scale(BuiltInSpellProperties.EFFECT_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        int strength = context.getProfile()
            .getDefinition()
            .getBaseProperties()
            .require(BuiltInSpellProperties.EFFECT_STRENGTH);
        double x = context.hasCaster() ? context.requireCaster().posX : context.getX();
        double y = context.hasCaster() ? context.requireCaster().boundingBox.minY : context.getY();
        double z = context.hasCaster() ? context.requireCaster().posZ : context.getZ();
        List<EntityLivingBase> targets = context.getWorld()
            .getEntitiesWithinAABB(
                EntityLivingBase.class,
                AxisAlignedBB.getBoundingBox(x - radius, y - radius, z - radius, x + radius, y + radius, z + radius));
        for (EntityLivingBase target : targets) {
            if (target == context.getCaster() || target.getDistanceSq(x, y, z) > radius * radius
                || !SpellDamage.canAffect(context.getOwner(), target)) continue;
            if (target instanceof EntityPlayer) {
                if (ModPotions.frost != null)
                    target.addPotionEffect(new PotionEffect(ModPotions.frost.id, duration, strength));
            } else if (FrozenEntityState.freeze(target, freeze)) context.getWorld()
                .playSoundAtEntity(
                    target,
                    "uraltezauber:spell.ice_statue.freeze",
                    1,
                    0.8F + context.getWorld().rand.nextFloat() * 0.4F);
        }
        int cx = MathHelper.floor_double(x), cy = MathHelper.floor_double(y), cz = MathHelper.floor_double(z),
            bound = (int) radius;
        for (int dx = -bound; dx <= bound; dx++) for (int dz = -bound; dz <= bound; dz++) {
            for (int offset = 0; offset <= bound; offset++) {
                boolean found = false;
                for (int side = 0; side < (offset == 0 ? 1 : 2); side++) {
                    int sy = cy + (side == 0 ? -offset : offset);
                    if (sy < 1 || sy >= context.getWorld()
                        .getHeight()
                        || !context.getWorld()
                            .blockExists(cx + dx, sy, cz + dz))
                        continue;
                    if (!context.getWorld()
                        .getBlock(cx + dx, sy - 1, cz + dz)
                        .getMaterial()
                        .blocksMovement()
                        && !context.getWorld()
                            .getBlock(cx + dx, sy - 1, cz + dz)
                            .getMaterial()
                            .isLiquid())
                        continue;
                    if (!context.getWorld()
                        .getBlock(cx + dx, sy, cz + dz)
                        .isReplaceable(context.getWorld(), cx + dx, sy, cz + dz)) continue;
                    double distance = Math.sqrt(dx * dx + (sy - y) * (sy - y) + dz * dz);
                    if (distance < radius && context.getWorld().rand.nextInt((int) (distance * 2) + 1) < radius)
                        SpellBlockFreezing.freeze(context.getOrigin(), cx + dx, sy - 1, cz + dz, 1, true);
                    found = true;
                    break;
                }
                if (found) break;
            }
        }
        UralteZauberNetwork.sendSpellAreaEffect(SpellIds.ICE_AGE, context.getWorld(), x, y, z, radius);
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell.ice_age", 1.5F, 1);
        return true;
    }
}
