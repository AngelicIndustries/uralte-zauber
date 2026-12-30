package industries.angelic.uraltezauber.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.util.ResourceLocation;

import industries.angelic.uraltezauber.common.network.PacketCastCue;

/**
 * What became of a cast that went wrong, shown without words. A refused cast shows what fell short with a dull thud:
 * too little outflux flashes the arc around the crosshair red, too little reserve flashes the reserve bar. A spell
 * that fizzles out sputters the arc out in grey, to the fizz from the wand. One whose target resisted it turns the
 * arc grey for a moment, the grey a resisting target shows before the cast, to a dull knock.
 */
public final class CastCue {

    private static final ResourceLocation THUD = new ResourceLocation("note.bd"),
        KNOCK = new ResourceLocation("dig.stone");
    /** How long a flash takes to fade, in milliseconds. */
    static final long FLASH = 700;

    public static void show(PacketCastCue.Cue cue) {
        if (cue == PacketCastCue.Cue.FIZZLE) {
            ChannelIndicator.sputter();
            return;
        }
        if (cue == PacketCastCue.Cue.RESISTED) {
            Minecraft.getMinecraft()
                .getSoundHandler()
                .playSound(PositionedSoundRecord.func_147674_a(KNOCK, 0.5F));
            ChannelIndicator.resist();
            return;
        }
        Minecraft.getMinecraft()
            .getSoundHandler()
            .playSound(PositionedSoundRecord.func_147674_a(THUD, 0.6F));
        if (cue == PacketCastCue.Cue.OUTFLUX) ChannelIndicator.flash();
        else MagicHud.flashReserve();
    }

    /** How strongly a flash begun at {@code since} shows now, from 1 fading to 0. */
    static float fading(long since) {
        long past = Minecraft.getSystemTime() - since;
        return past < 0 || past >= FLASH ? 0 : 1 - (float) past / FLASH;
    }

    private CastCue() {}
}
