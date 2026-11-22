package org.fentanylsolutions.uraltezauber.common.effect;

import java.lang.reflect.Field;

import net.minecraft.potion.Potion;

import cpw.mods.fml.relauncher.ReflectionHelper;

/** Whether a status harms, on either side: {@link Potion#isBadEffect()} exists only on the client. */
public final class HarmfulEffects {

    private static final Field BAD = ReflectionHelper.findField(Potion.class, "isBadEffect", "field_76418_K");

    public static boolean harmful(Potion potion) {
        try {
            return potion != null && BAD.getBoolean(potion);
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException(exception);
        }
    }

    public static boolean harmful(int potionId) {
        return potionId >= 0 && potionId < Potion.potionTypes.length && harmful(Potion.potionTypes[potionId]);
    }

    private HarmfulEffects() {}
}
