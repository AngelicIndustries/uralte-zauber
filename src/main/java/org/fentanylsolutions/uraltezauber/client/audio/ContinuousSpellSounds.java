package org.fentanylsolutions.uraltezauber.client.audio;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Client-side start/loop/end audio for server-authoritative continuous casts.
 */
@SideOnly(Side.CLIENT)
public final class ContinuousSpellSounds {

    public static final ContinuousSpellSounds INSTANCE = new ContinuousSpellSounds();

    private final Map<Integer, SoundLoop> active = new HashMap<>();
    private final Map<UUID, FixedSoundLoop> positional = new HashMap<>();

    public static void init() {
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
    }

    public void setCasting(int casterEntityId, ResourceLocation spellId, boolean casting) {
        SoundLoop previous = active.get(casterEntityId);
        // An automatic session can end after a new manual spell has already started.
        if (!casting && previous != null && !previous.matches(spellId)) {
            return;
        }
        if (casting && previous != null && previous.matches(spellId)) {
            return;
        }
        active.remove(casterEntityId);
        if (previous != null) {
            previous.end();
        }
        if (!casting) {
            return;
        }

        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.theWorld;
        Entity entity = world == null ? null : world.getEntityByID(casterEntityId);
        if (entity instanceof EntityLivingBase caster) {
            SoundLoop loop = new SoundLoop(caster, spellId, volume(spellId));
            active.put(casterEntityId, loop);
            loop.start();
        }
    }

    /** Returns the latest server-confirmed continuous-cast state. */
    public boolean isCasting(int casterEntityId, ResourceLocation spellId) {
        SoundLoop loop = active.get(casterEntityId);
        return loop != null && loop.matches(spellId);
    }

    public void setCasting(UUID sessionId, ResourceLocation spellId, double x, double y, double z, boolean casting) {
        FixedSoundLoop previous = positional.get(sessionId);
        if (casting && previous != null && previous.matches(spellId)) {
            previous.refresh();
            return;
        }
        positional.remove(sessionId);
        if (previous != null) {
            previous.end();
        }
        if (!casting) {
            return;
        }

        FixedSoundLoop loop = new FixedSoundLoop(spellId, x, y, z, volume(spellId));
        positional.put(sessionId, loop);
        loop.start();
    }

    public void clear() {
        active.values()
            .forEach(SoundLoop::end);
        active.clear();
        positional.values()
            .forEach(FixedSoundLoop::end);
        positional.clear();
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Iterator<Map.Entry<Integer, SoundLoop>> iterator = active.entrySet()
            .iterator();
        while (iterator.hasNext()) {
            SoundLoop loop = iterator.next()
                .getValue();
            if (!loop.update()) {
                loop.end();
                iterator.remove();
            }
        }
        Iterator<Map.Entry<UUID, FixedSoundLoop>> positionalIterator = positional.entrySet()
            .iterator();
        while (positionalIterator.hasNext()) {
            FixedSoundLoop loop = positionalIterator.next()
                .getValue();
            if (!loop.update()) {
                loop.end();
                positionalIterator.remove();
            }
        }
    }

    private static float volume(ResourceLocation spellId) {
        if (SpellIds.FIRE_BREATH.equals(spellId)) return 3;
        if (SpellIds.WALL_OF_FROST.equals(spellId)) return 0.5F;
        if (SpellIds.FLAME_RAY.equals(spellId)) {
            return 2.5F;
        }
        if (SpellIds.LEVITATION.equals(spellId)) {
            return 0.5F;
        }
        return SpellIds.LIFE_DRAIN.equals(spellId) || SpellIds.SHADOW_WARD.equals(spellId) ? 0.6F : 1;
    }

    private static final class SoundLoop {

        private final EntityLivingBase caster;
        private final ResourceLocation spellId;
        private final TrackingSound dummyStart;
        private final TrackingSound start;
        private final TrackingSound loop;
        private final TrackingSound end;
        private boolean looping;
        private boolean ended;

        private SoundLoop(EntityLivingBase caster, ResourceLocation spellId, float volume) {
            this.caster = caster;
            this.spellId = spellId;
            String path = "spell." + spellId.getResourcePath();
            dummyStart = new TrackingSound(caster, sound(path + ".start"), 0.00001F, false);
            start = new TrackingSound(caster, sound(path + ".start"), volume, false);
            loop = new TrackingSound(caster, sound(path + ".loop"), volume, true);
            end = new TrackingSound(caster, sound(path + ".end"), volume, false);
        }

        private void start() {
            // Guardian Beam retains channel state, but its original audio is a server-timed 50-tick pulse.
            if (SpellIds.GUARDIAN_BEAM.equals(spellId)) return;
            SoundHandler handler = Minecraft.getMinecraft()
                .getSoundHandler();
            handler.playSound(dummyStart);
            handler.playDelayedSound(start, 2);
        }

        private boolean matches(ResourceLocation candidate) {
            return spellId.equals(candidate) && !ended;
        }

        private boolean update() {
            Minecraft minecraft = Minecraft.getMinecraft();
            if (ended || minecraft.theWorld == null || caster.isDead || caster.worldObj != minecraft.theWorld) {
                return false;
            }
            if (SpellIds.GUARDIAN_BEAM.equals(spellId)) return true;
            if (!looping && !minecraft.getSoundHandler()
                .isSoundPlaying(dummyStart)) {
                minecraft.getSoundHandler()
                    .playSound(loop);
                looping = true;
            }
            return true;
        }

        private void end() {
            if (ended) {
                return;
            }
            ended = true;
            if (SpellIds.GUARDIAN_BEAM.equals(spellId)) return;
            SoundHandler handler = Minecraft.getMinecraft()
                .getSoundHandler();
            handler.stopSound(dummyStart);
            handler.stopSound(start);
            handler.stopSound(loop);
            dummyStart.stop();
            start.stop();
            loop.stop();
            handler.playSound(end);
        }

        private static ResourceLocation sound(String path) {
            return new ResourceLocation(UralteZauber.MODID, path);
        }
    }

    private static final class FixedSoundLoop {

        private static final int REFRESH_TIMEOUT_TICKS = 65;

        private final ResourceLocation spellId;
        private final FixedTrackingSound dummyStart;
        private final FixedTrackingSound start;
        private final FixedTrackingSound loop;
        private final FixedTrackingSound end;
        private int refreshTimeout = REFRESH_TIMEOUT_TICKS;
        private boolean looping;
        private boolean ended;

        private FixedSoundLoop(ResourceLocation spellId, double x, double y, double z, float volume) {
            this.spellId = spellId;
            String path = "spell." + spellId.getResourcePath();
            dummyStart = new FixedTrackingSound(sound(path + ".start"), x, y, z, 0.00001F, false);
            start = new FixedTrackingSound(sound(path + ".start"), x, y, z, volume, false);
            loop = new FixedTrackingSound(sound(path + ".loop"), x, y, z, volume, true);
            end = new FixedTrackingSound(sound(path + ".end"), x, y, z, volume, false);
        }

        private void start() {
            if (SpellIds.GUARDIAN_BEAM.equals(spellId)) return;
            SoundHandler handler = Minecraft.getMinecraft()
                .getSoundHandler();
            handler.playSound(dummyStart);
            handler.playDelayedSound(start, 2);
        }

        private boolean matches(ResourceLocation candidate) {
            return spellId.equals(candidate) && !ended;
        }

        private void refresh() {
            refreshTimeout = REFRESH_TIMEOUT_TICKS;
        }

        private boolean update() {
            Minecraft minecraft = Minecraft.getMinecraft();
            if (ended || minecraft.theWorld == null || --refreshTimeout <= 0) {
                return false;
            }
            if (SpellIds.GUARDIAN_BEAM.equals(spellId)) return true;
            if (!looping && !minecraft.getSoundHandler()
                .isSoundPlaying(dummyStart)) {
                minecraft.getSoundHandler()
                    .playSound(loop);
                looping = true;
            }
            return true;
        }

        private void end() {
            if (ended) {
                return;
            }
            ended = true;
            if (SpellIds.GUARDIAN_BEAM.equals(spellId)) return;
            SoundHandler handler = Minecraft.getMinecraft()
                .getSoundHandler();
            handler.stopSound(dummyStart);
            handler.stopSound(start);
            handler.stopSound(loop);
            dummyStart.stop();
            start.stop();
            loop.stop();
            handler.playSound(end);
        }
    }

    private static final class TrackingSound extends MovingSound {

        private final EntityLivingBase source;

        private TrackingSound(EntityLivingBase source, ResourceLocation sound, float volume, boolean repeat) {
            super(sound);
            this.source = source;
            this.volume = volume;
            this.field_147663_c = 1;
            this.repeat = repeat;
            update();
        }

        @Override
        public void update() {
            xPosF = (float) source.posX;
            yPosF = (float) source.posY;
            zPosF = (float) source.posZ;
            if (source.isDead) {
                donePlaying = true;
            }
        }

        private void stop() {
            donePlaying = true;
        }
    }

    private static final class FixedTrackingSound extends MovingSound {

        private FixedTrackingSound(ResourceLocation sound, double x, double y, double z, float volume, boolean repeat) {
            super(sound);
            xPosF = (float) x;
            yPosF = (float) y;
            zPosF = (float) z;
            this.volume = volume;
            field_147663_c = 1;
            this.repeat = repeat;
        }

        @Override
        public void update() {}

        private void stop() {
            donePlaying = true;
        }
    }

    private static ResourceLocation sound(String path) {
        return new ResourceLocation(UralteZauber.MODID, path);
    }

    private ContinuousSpellSounds() {}
}
