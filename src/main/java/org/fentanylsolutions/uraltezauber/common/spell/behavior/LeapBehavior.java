package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

public final class LeapBehavior implements SpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.leap";
    private static final float CAST_SOUND_VOLUME = 0.5F;
    private static final float CAST_SOUND_PITCH = 1;

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return origin.hasCaster() && source != SpellCastSource.NPC;
    }

    @Override
    public boolean cast(SpellCastContext context) {
        EntityLivingBase caster = context.getCaster();
        if (!caster.onGround) {
            return false;
        }

        double horizontalSpeed = context.getProfile()
            .getDefinition()
            .getBaseProperties()
            .require(BuiltInSpellProperties.HORIZONTAL_SPEED);
        double verticalSpeed = context.getProfile()
            .scale(BuiltInSpellProperties.VERTICAL_SPEED, BuiltInSpellModifiers.POTENCY);
        if (horizontalSpeed > Float.MAX_VALUE || verticalSpeed > Float.MAX_VALUE) {
            return false;
        }

        applyVelocity(caster, horizontalSpeed, verticalSpeed);
        UralteZauberNetwork.sendSpellEntityEffect(SpellIds.LEAP, caster);
        context.getWorld()
            .playSoundAtEntity(caster, CAST_SOUND, CAST_SOUND_VOLUME, CAST_SOUND_PITCH);
        caster.swingItem();
        return true;
    }

    static void applyVelocity(EntityLivingBase caster, double horizontalSpeed, double verticalSpeed) {
        Vec3 look = caster.getLookVec();
        caster.motionY = verticalSpeed;
        caster.addVelocity(look.xCoord * horizontalSpeed, 0, look.zCoord * horizontalSpeed);
        caster.velocityChanged = true;
    }
}
