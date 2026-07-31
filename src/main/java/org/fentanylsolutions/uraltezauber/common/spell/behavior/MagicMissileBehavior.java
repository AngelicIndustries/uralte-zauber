package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.entity.EntityMagicMissile;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;

public final class MagicMissileBehavior implements SpellBehavior {

    private static final String CAST_SOUND = "uraltezauber:spell.magic_missile";
    private static final float CAST_SOUND_VOLUME = 1;
    private static final float CAST_SOUND_PITCH = 1.4F;
    private static final float CAST_SOUND_PITCH_VARIATION = 0.4F;
    private static final float DISPENSER_INACCURACY = 1;

    @Override
    public boolean supportsOrigin(SpellCastOrigin origin) {
        return true;
    }

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return origin.hasCaster() || source == SpellCastSource.DISPENSER
            || source == SpellCastSource.COMMAND
            || source == SpellCastSource.OTHER;
    }

    @Override
    public boolean cast(SpellCastContext context) {
        double resolvedDamage = context.getProfile()
            .scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY);
        double resolvedRange = context.getProfile()
            .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
        if (resolvedDamage > Float.MAX_VALUE || resolvedRange <= 0) {
            return false;
        }
        EntityMagicMissile missile = context.hasCaster()
            ? new EntityMagicMissile(context.getWorld(), context.requireCaster(), (float) resolvedDamage, resolvedRange)
            : new EntityMagicMissile(
                context.getWorld(),
                context.getOwner(),
                context.getX(),
                context.getY(),
                context.getZ(),
                context.getDirection(),
                (float) resolvedDamage,
                resolvedRange,
                DISPENSER_INACCURACY);
        boolean spawned = context.getWorld()
            .spawnEntityInWorld(missile);
        if (spawned) {
            float pitch = CAST_SOUND_PITCH + CAST_SOUND_PITCH_VARIATION * (context.getWorld().rand.nextFloat() - 0.5F);
            if (context.hasCaster()) {
                context.getWorld()
                    .playSoundAtEntity(context.requireCaster(), CAST_SOUND, CAST_SOUND_VOLUME, pitch);
            } else {
                context.getWorld()
                    .playSoundEffect(
                        context.getX() - context.getDirection().xCoord,
                        context.getY() - context.getDirection().yCoord,
                        context.getZ() - context.getDirection().zCoord,
                        CAST_SOUND,
                        CAST_SOUND_VOLUME,
                        pitch);
            }
        }
        return spawned;
    }
}
