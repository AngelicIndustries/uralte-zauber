package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.util.MathHelper;

import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.entity.EntitySpellBoulder;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;

public final class BoulderBehavior implements SpellBehavior {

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
        var p = context.getProfile();
        int duration = p.scale(BuiltInSpellProperties.DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        // Packs written before Boulder exposed a radius used this fixed size.
        double baseRadius = p.getDefinition()
            .getBaseProperties()
            .contains(BuiltInSpellProperties.EFFECT_RADIUS) ? p.base(BuiltInSpellProperties.EFFECT_RADIUS) : 1.1875;
        double radius = Math.min(
            4,
            baseRadius * p.getModifiers()
                .get(BuiltInSpellModifiers.BLAST_RADIUS));
        float damage = (float) p.scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY);
        if (duration <= 0 || radius <= 0 || !Double.isFinite(radius) || !Float.isFinite(damage)) return false;
        double dx = context.getDirection().xCoord, dz = context.getDirection().zCoord;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        if (horizontal > 1e-5) {
            dx /= horizontal;
            dz /= horizontal;
        } else if (context.hasCaster()) {
            double yaw = Math.toRadians(context.requireCaster().rotationYaw);
            dx = -Math.sin(yaw);
            dz = Math.cos(yaw);
        }
        double offset = 1 + Math.max(0, radius - 1.1875);
        double x = (context.hasCaster() ? context.requireCaster().posX : context.getX()) + dx * offset;
        double y = context.hasCaster() ? context.requireCaster().boundingBox.minY + 1.6 : context.getY();
        double z = (context.hasCaster() ? context.requireCaster().posZ : context.getZ()) + dz * offset;
        if (y < 0 || y + radius * 2 >= context.getWorld()
            .getHeight()
            || !context.getWorld()
                .blockExists(MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z)))
            return false;
        EntitySpellBoulder rock = new EntitySpellBoulder(context.getWorld());
        double speed = p.base(BuiltInSpellProperties.SPEED);
        rock.configure(
            dx * speed,
            dz * speed,
            p.base(BuiltInSpellProperties.KNOCKBACK_STRENGTH)
                .floatValue());
        rock.initialize(context.getOwner(), x, y, z, duration, radius, damage, 0);
        rock.rotationYaw = rock.prevRotationYaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        if (!context.getWorld()
            .spawnEntityInWorld(rock)) return false;
        SpellBehaviorEffects.playSound(
            context,
            industries.angelic.uraltezauber.common.compat.etfuturum.EtFuturumAssets.soundOrFallback(
                industries.angelic.uraltezauber.common.compat.etfuturum.EtFuturumAssets.EVOKER_PREPARE_ATTACK,
                "uraltezauber:spell.boulder"),
            1,
            1);
        return true;
    }
}
