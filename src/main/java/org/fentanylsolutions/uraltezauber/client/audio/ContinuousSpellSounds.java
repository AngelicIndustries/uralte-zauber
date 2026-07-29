package org.fentanylsolutions.uraltezauber.client.audio;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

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

    public static void init() {
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
    }

    public void setCasting(int casterEntityId, ResourceLocation spellId, boolean casting) {
        SoundLoop previous = active.get(casterEntityId);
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
    }

    private static float volume(ResourceLocation spellId) {
        return SpellIds.FLAME_RAY.equals(spellId) ? 2.5F : 1;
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

    private ContinuousSpellSounds() {}
}
