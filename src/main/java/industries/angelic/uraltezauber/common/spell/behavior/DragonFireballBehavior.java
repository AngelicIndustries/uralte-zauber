package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.EntityLiving;
import net.minecraft.util.Vec3;

import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.common.entity.EntityDragonSpellFireball;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.DragonBreathStats;

public final class DragonFireballBehavior implements SpellBehavior {

    @Override
    public boolean supportsOrigin(SpellCastOrigin origin) {
        return origin.hasCaster();
    }

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return origin.hasCaster();
    }

    @Override
    public boolean cast(SpellCastContext context) {
        if (!context.hasCaster()) return false;
        double acceleration = context.getProfile()
            .scale(BuiltInSpellProperties.ACCELERATION, BuiltInSpellModifiers.RANGE);
        if (!Double.isFinite(acceleration) || acceleration <= 0 || acceleration > 1) return false;
        Vec3 direction = context.getDirection();
        double x = context.getX(), y = context.getY() - .1, z = context.getZ();
        if (context.getSource() == SpellCastSource.NPC) {
            if (!(context.getCaster() instanceof EntityLiving mob) || mob.getAttackTarget() == null) return false;
            var target = mob.getAttackTarget();
            direction = Vec3
                .createVectorHelper(target.posX - x, target.boundingBox.minY + target.height / 2 - y, target.posZ - z)
                .normalize();
        } else {
            x += direction.xCoord;
            y += direction.yCoord;
            z += direction.zCoord;
        }
        if (direction.lengthVector() < 1e-6) return false;
        DragonBreathStats stats;
        try {
            stats = DragonBreathStats.resolve(context.getProfile());
        } catch (IllegalArgumentException exception) {
            return false;
        }
        var projectile = new EntityDragonSpellFireball(
            context.getWorld(),
            context.getOwner(),
            x,
            y,
            z,
            direction,
            acceleration,
            stats);
        if (!context.getWorld()
            .spawnEntityInWorld(projectile)) return false;
        context.requireCaster()
            .swingItem();
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell.dragon_fireball", 1, 1);
        return true;
    }
}
