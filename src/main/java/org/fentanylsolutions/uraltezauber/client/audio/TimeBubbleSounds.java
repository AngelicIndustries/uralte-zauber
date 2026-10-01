package org.fentanylsolutions.uraltezauber.client.audio;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.world.World;
import net.minecraftforge.client.event.sound.SoundEvent;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.uraltezauber.common.entity.EntityTimeBubble;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Waits for the actual cast source to finish before starting the corresponding pre-timed clock clip. */
public final class TimeBubbleSounds {

    private static final TimeBubbleSounds INSTANCE = new TimeBubbleSounds();
    private final List<Cast> casts = new ArrayList<>();
    private final List<Pending> pending = new ArrayList<>();
    private long tick;

    public static void init() {
        MinecraftForge.EVENT_BUS.register(INSTANCE);
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
    }

    public static void play(EntityTimeBubble bubble) {
        for (Pending existing : INSTANCE.pending) if (existing.bubble == bubble) return;
        INSTANCE.pending.add(new Pending(bubble, INSTANCE.tick));
    }

    @SubscribeEvent
    public void onSoundSource(SoundEvent.SoundSourceEvent event) {
        // This is the final source after sound replacement hooks, not a second/dummy cast sound.
        String name = event.sound.getPositionedSoundLocation()
            .toString();
        if (!name.equals("uraltezauber:spell.speed_time.start") && !name.equals("uraltezauber:spell.slow_time")) return;
        var world = Minecraft.getMinecraft().theWorld;
        if (world == null) return;
        if (casts.size() >= 64) casts.remove(0);
        casts.add(new Cast(event.sound, world, name.equals("uraltezauber:spell.speed_time.start"), tick));
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getMinecraft();
        if (mc.theWorld == null) {
            pending.clear();
            casts.clear();
            return;
        }
        casts.removeIf(cast -> cast.world != mc.theWorld || tick - cast.tick > 200);
        if (mc.isGamePaused()) return;
        tick++;
        Iterator<Pending> iterator = pending.iterator();
        while (iterator.hasNext()) {
            Pending waiting = iterator.next();
            EntityTimeBubble bubble = waiting.bubble;
            if (bubble.isDead || bubble.worldObj != mc.theWorld || bubble.remaining(0) <= 0) {
                iterator.remove();
                continue;
            }
            if (waiting.cast == null) {
                Cast nearest = null;
                double nearestDistance = 4;
                for (Cast candidate : casts) {
                    if (candidate.fast != bubble.accelerated() || candidate.world != bubble.worldObj) continue;
                    double distance = bubble.getDistanceSq(
                        candidate.sound.getXPosF(),
                        candidate.sound.getYPosF(),
                        candidate.sound.getZPosF());
                    // Prefer the newest nearby cast on rapid recasts at the same location.
                    if (distance < 4 && (nearest == null || candidate.tick > nearest.tick
                        || candidate.tick == nearest.tick && distance < nearestDistance)) {
                        nearest = candidate;
                        nearestDistance = distance;
                    }
                }
                if (nearest != null) {
                    waiting.cast = nearest;
                    casts.remove(nearest);
                }
            }
            // Give spawn/sound packets and OpenAL source creation a short grace period.
            if (tick - waiting.tick < 3) continue;
            if (waiting.cast != null) {
                if (tick - waiting.cast.tick < 3 || mc.getSoundHandler()
                    .isSoundPlaying(waiting.cast.sound)) continue;
            } else {
                // No source was audible/registered (muted, loaded or newly tracked field). These are the
                // rounded-up durations of our 1.484 s / 3.539 s cast clips, not playback-speed controls.
                int castTicks = bubble.accelerated() ? 30 : 71;
                if (bubble.formationAge(0) < castTicks) continue;
            }
            mc.getSoundHandler()
                .playSound(
                    new TimedConstructSound(
                        bubble,
                        bubble.accelerated() ? "uraltezauber:entity.time_bubble.clock.fast"
                            : "uraltezauber:entity.time_bubble.clock.slow",
                        .55F,
                        1,
                        8));
            iterator.remove();
        }
    }

    private static final class Pending {

        final EntityTimeBubble bubble;
        final long tick;
        Cast cast;

        Pending(EntityTimeBubble bubble, long tick) {
            this.bubble = bubble;
            this.tick = tick;
        }
    }

    private static final class Cast {

        final ISound sound;
        final World world;
        final boolean fast;
        final long tick;

        Cast(ISound sound, World world, boolean fast, long tick) {
            this.sound = sound;
            this.world = world;
            this.fast = fast;
            this.tick = tick;
        }
    }

    private TimeBubbleSounds() {}
}
