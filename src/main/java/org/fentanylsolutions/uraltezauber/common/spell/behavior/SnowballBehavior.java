package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySpellSnowball;

public final class SnowballBehavior extends ThrowableSpellBehavior<EntitySpellSnowball> {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.snowball";

    public SnowballBehavior() {
        super(CAST_SOUND, 0.5F, 0.4F, 0.2F);
    }

    @Override
    protected boolean isValid(SpellCastContext context) {
        double potency = context.getProfile()
            .getModifiers()
            .get(BuiltInSpellModifiers.POTENCY);
        return potency <= Float.MAX_VALUE;
    }

    @Override
    protected EntitySpellSnowball createProjectile(SpellCastContext context) {
        float potency = (float) context.getProfile()
            .getModifiers()
            .get(BuiltInSpellModifiers.POTENCY);
        return new EntitySpellSnowball(context.getWorld(), context.getCaster(), potency);
    }
}
