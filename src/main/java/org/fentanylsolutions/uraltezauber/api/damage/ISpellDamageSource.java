package org.fentanylsolutions.uraltezauber.api.damage;

import java.util.UUID;

import net.minecraft.util.ResourceLocation;

public interface ISpellDamageSource {

    ResourceLocation getSpellId();

    UUID getOwnerId();

    SpellDamageType getSpellDamageType();

    boolean isRetaliatory();
}
