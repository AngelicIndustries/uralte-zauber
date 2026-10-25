package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.EntityLivingBase;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.entity.EntityForceArrow;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;

/** Official straight, one-second Force Arrow for players, NPCs, dispensers, and commands. */
public final class ForceArrowBehavior implements SpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.force_arrow";
    private static final float CAST_SOUND_VOLUME = 1;
    private static final float CAST_SOUND_PITCH = 1.3F;
    private static final float CAST_SOUND_PITCH_VARIATION = 0.2F;
    private static final int LIFETIME = 20;
    private static final double MAX_RANGE = 1024;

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
        if (range <= 0 || range > MAX_RANGE
            || damage < 0
            || damage > Float.MAX_VALUE
            || !Double.isFinite(range)
            || !Double.isFinite(damage)) {
            return false;
        }

        float speed = (float) (range / LIFETIME);
        EntityLivingBase caster = context.getCaster();
        EntityForceArrow arrow;
        if (caster == null) {
            arrow = new EntityForceArrow(context.getWorld(), context.getOwner(), (float) damage);
            arrow.launch(context.getX(), context.getY(), context.getZ(), context.getDirection(), speed, 1);
        } else {
            arrow = new EntityForceArrow(context.getWorld(), caster, (float) damage);
            arrow.aim(caster, speed);
        }
        if (context.getSource() == SpellCastSource.WAND
            && caster instanceof net.minecraft.entity.player.EntityPlayer player
            && !player.capabilities.isCreativeMode)
            arrow.setRefundableMana(
                context.getProfile()
                    .getManaCost());
        boolean spawned = context.getWorld()
            .spawnEntityInWorld(arrow);
        if (spawned) {
            float pitch = CAST_SOUND_PITCH + CAST_SOUND_PITCH_VARIATION * (context.getWorld().rand.nextFloat() - 0.5F);
            SpellBehaviorEffects.playSound(context, CAST_SOUND, CAST_SOUND_VOLUME, pitch);
        }
        return spawned;
    }
}
