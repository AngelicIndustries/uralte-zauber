package org.fentanylsolutions.uraltezauber.client.audio;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.common.entity.EntityTimedArea;

/** One positional loop, stopped on expiry or world change. */
public final class TimedConstructSound extends MovingSound {

    private final EntityTimedArea source;
    private final float gain;
    private final float audibleRadius;

    public TimedConstructSound(EntityTimedArea source, String event, float gain) {
        this(source, event, gain, 1);
    }

    public TimedConstructSound(EntityTimedArea source, String event, float gain, float pitch) {
        this(source, event, gain, pitch, 0);
    }

    /** Positive radius adds a local fade/cutoff; zero preserves vanilla attenuation for existing callers. */
    public TimedConstructSound(EntityTimedArea source, String event, float gain, float pitch, float audibleRadius) {
        super(new ResourceLocation(event));
        this.source = source;
        this.gain = gain;
        this.audibleRadius = audibleRadius;
        field_147663_c = pitch;
        repeat = true;
        update();
        // Vanilla discards zero-volume sounds at registration. Prime a distant loop inaudibly once so
        // it can become audible when approached; subsequent ticks really reach zero outside the radius.
        if (audibleRadius > 0 && gain > 0 && !donePlaying) volume = Math.max(volume, .0001F);
    }

    @Override
    public void update() {
        xPosF = (float) source.posX;
        yPosF = (float) source.posY;
        zPosF = (float) source.posZ;
        volume = gain * source.appearance(0);
        var mc = Minecraft.getMinecraft();
        if (audibleRadius > 0) {
            var listener = mc.thePlayer == null ? null
                : org.fentanylsolutions.uraltezauber.client.particle.PossessionEffects.cameraPlayer(mc.thePlayer);
            if (listener == null) {
                volume = 0;
            } else {
                double distance = Math.sqrt(source.getDistanceSq(listener.posX, listener.posY, listener.posZ));
                float edge = (float) Math.max(0, Math.min(1, distance * 2 / audibleRadius - 1));
                volume *= 1 - edge * edge * (3 - 2 * edge);
            }
        }
        if (source instanceof org.fentanylsolutions.uraltezauber.common.entity.EntitySpellBoulder && !source.onGround)
            volume = 0;
        if (source.isDead || source.worldObj != mc.theWorld) donePlaying = true;
    }
}
