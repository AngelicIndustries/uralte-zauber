package industries.angelic.uraltezauber.config;

import com.gtnewhorizon.gtnhlib.config.Config;

import industries.angelic.uraltezauber.UralteZauber;

@Config(modid = UralteZauber.MODID, category = "client", configSubDirectory = UralteZauber.MODID)
@Config.LangKeyPattern(pattern = "%mod.config.%cat.%field")
public final class ClientConfig {

    @Config.Comment("Show the selected spell and cooldown HUD while holding a wand.")
    @Config.DefaultBoolean(true)
    public static boolean showWandHud = true;

    @Config.Comment({
        "Seconds the reserve and stamina bars stay after the player puts their wand away, or after either",
        "last fell; then they fade out. Negative keeps them always." })
    @Config.DefaultDouble(5)
    @Config.RangeDouble(min = -1, max = 3600)
    public static double magicBarsLingerSeconds = 5;

    @Config.Comment("Show the charge meter around the crosshair while charging a wand.")
    @Config.DefaultBoolean(true)
    public static boolean showChargeMeter = true;

    @Config.Comment("Allow Shift plus the mouse wheel to select the previous or next wand spell.")
    @Config.DefaultBoolean(true)
    public static boolean enableShiftScrollSpellSelection = true;

    @Config.Comment("Show Ancient Compass destination markers while Transportation is selected.")
    @Config.DefaultBoolean(true)
    public static boolean showTransportationMarkers = true;

    @Config.Comment("Pause integrated singleplayer while a spell book is open.")
    @Config.DefaultBoolean(true)
    public static boolean booksPauseGame = true;

    @Config.Comment("Allow Uralte Zauber entities to emit dynamic light when Angelica dynamic lights are available.")
    @Config.DefaultBoolean(true)
    public static boolean enableDynamicLights = true;

    @Config.Comment("Show the short flash and FOV pulse used by Blink, Banish, and Sixth Sense.")
    @Config.DefaultBoolean(true)
    public static boolean enableBlinkEffect = true;

    @Config.Comment("Shake the camera briefly when a lightning hammer lands nearby after a large fall.")
    @Config.DefaultBoolean(true)
    public static boolean enableScreenShake = true;

    @Config.Comment("Use the official spell-specific wand casting poses and first-person ray alignment.")
    @Config.DefaultBoolean(true)
    public static boolean enableCastingAnimations = true;

    @Config.Comment("Show an elemental particle helix around a wand when its selected spell is ready to cast.")
    @Config.DefaultBoolean(true)
    public static boolean enableWandReadyEffects = true;

    @Config.Comment("Colour of the Black Hole's rim and disc. Use raum for the element colour or #RRGGBB.")
    @Config.DefaultString("raum")
    public static String blackHoleColour = "raum";

    @Config.Comment("How far the view through a Forcefield bends where its wall slants away, in screen heights.")
    @Config.DefaultDouble(0.045)
    @Config.RangeDouble(min = 0, max = 0.2)
    public static double forcefieldRefraction = 0.045;

    @Config.Comment({ "How far apart a Forcefield splits the colours of what is seen through it.",
        "Red bends this share of the way less than green, blue this share more." })
    @Config.DefaultDouble(0.5)
    @Config.RangeDouble(min = 0, max = 2)
    public static double forcefieldColourSplit = 0.5;

    @Config.Comment("Select the lightning effect shown around a wand whose selected spell is ready to cast.")
    @Config.DefaultEnum("ANIMATED_SPARKS")
    public static LightningReadyEffectMode lightningReadyEffectMode = LightningReadyEffectMode.ANIMATED_SPARKS;

    public enum LightningReadyEffectMode {

        ANIMATED_SPARKS,
        CRACKLING_CORONA,
        GAPPED_HELIX,
        CONTINUOUS_HELIX
    }

    private ClientConfig() {}
}
