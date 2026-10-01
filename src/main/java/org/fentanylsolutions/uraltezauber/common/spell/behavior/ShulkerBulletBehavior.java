package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.compat.etfuturum.EtFuturumAssets;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySpellShulkerBullet;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;

public final class ShulkerBulletBehavior implements SpellBehavior {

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
        double range = context.getProfile()
            .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
        double damage = context.getProfile()
            .scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY);
        if (!Double.isFinite(range) || range <= 0
            || range > 128
            || !Double.isFinite(damage)
            || damage > Float.MAX_VALUE) return false;
        double x = context.getX(), y = context.hasCaster() ? context.requireCaster().boundingBox.minY : context.getY(),
            z = context.getZ();
        EntityLivingBase target = null;
        double nearest = range * range;
        for (Object object : context.getWorld()
            .getEntitiesWithinAABB(
                EntityLivingBase.class,
                AxisAlignedBB.getBoundingBox(x - range, y - range, z - range, x + range, y + range, z + range))) {
            EntityLivingBase candidate = (EntityLivingBase) object;
            double distance = candidate.getDistanceSq(x, y, z);
            if (candidate != context.getCaster() && candidate.isEntityAlive()
                && distance <= nearest
                && SpellDamage.canAffect(context.getOwner(), candidate)) {
                target = candidate;
                nearest = distance;
            }
        }
        if (target == null) return false;
        EntitySpellShulkerBullet bullet = new EntitySpellShulkerBullet(context.getWorld());
        if (context.hasCaster()) {
            x = MathHelper.floor_double(x) + .5;
            y = MathHelper.floor_double(y) + .5;
            z = MathHelper.floor_double(z) + .5;
        }
        bullet.initialize(context.getOwner(), x, y, z, 600, .15625, (float) damage, 0);
        var properties = context.getProfile()
            .getDefinition()
            .getBaseProperties();
        var look = context.getDirection();
        ForgeDirection direction = context.hasCaster() ? ForgeDirection.UP
            : Math.abs(look.yCoord) > .5 ? ForgeDirection.UP
                : Math.abs(look.xCoord) > .5 ? ForgeDirection.EAST : ForgeDirection.SOUTH;
        bullet.aim(
            target,
            direction,
            properties.require(BuiltInSpellProperties.EFFECT_DURATION),
            properties.require(BuiltInSpellProperties.EFFECT_STRENGTH));
        if (!context.getWorld()
            .spawnEntityInWorld(bullet)) return false;
        SpellBehaviorEffects.playSound(
            context,
            EtFuturumAssets.soundOrFallback(EtFuturumAssets.SHULKER_SHOOT, "uraltezauber:spell.shulker_bullet"),
            2,
            1);
        return true;
    }
}
