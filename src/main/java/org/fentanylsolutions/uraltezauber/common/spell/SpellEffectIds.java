package org.fentanylsolutions.uraltezauber.common.spell;

import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.UralteZauber;

/** Internal network effect IDs which are not castable spell registry entries. */
public final class SpellEffectIds {

    public static final ResourceLocation STATUE_SHATTERED = new ResourceLocation(
        UralteZauber.MODID,
        "statue_shattered");

    /** A creature the Ray of Purification killed turning to light, as Disintegration turns one to ash. */
    public static final ResourceLocation PURIFIED = new ResourceLocation(UralteZauber.MODID, "purified");

    public static final ResourceLocation RESURRECTION_WAIT = new ResourceLocation(
        UralteZauber.MODID,
        "resurrection_wait");
    public static final ResourceLocation RESURRECTION_READY = new ResourceLocation(
        UralteZauber.MODID,
        "resurrection_ready");

    public static final ResourceLocation FORCEFIELD_SHATTER = new ResourceLocation(
        UralteZauber.MODID,
        "forcefield_shatter");

    public static final ResourceLocation BLINK_ARRIVAL = new ResourceLocation(UralteZauber.MODID, "blink_arrival");
    public static final ResourceLocation CELESTIAL_SCORCH = new ResourceLocation(
        UralteZauber.MODID,
        "celestial_scorch");

    private SpellEffectIds() {}
}
