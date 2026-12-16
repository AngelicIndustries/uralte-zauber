package industries.angelic.uraltezauber.client.audio;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;

import industries.angelic.uraltezauber.UralteZauber;

/** The same pulses that move the sparkles keep one quiet hum alive per mage. */
public final class CrystalTapSound extends MovingSound {

    private static final Map<EntityPlayer, CrystalTapSound> ACTIVE = new WeakHashMap<>();
    private int ticks;

    private CrystalTapSound() {
        super(new ResourceLocation(UralteZauber.MODID, "block.crystal.tap"));
        repeat = true;
        field_147663_c = 1.15F;
    }

    public static void pulse(EntityPlayer mage, double x, double y, double z) {
        Minecraft mc = Minecraft.getMinecraft();
        CrystalTapSound sound = ACTIVE.get(mage);
        boolean start = sound == null || sound.donePlaying
            || !mc.getSoundHandler()
                .isSoundPlaying(sound);
        if (start) {
            sound = new CrystalTapSound();
            ACTIVE.put(mage, sound);
        }
        sound.xPosF = (float) x;
        sound.yPosF = (float) y;
        sound.zPosF = (float) z;
        sound.volume = .32F;
        sound.ticks = 6;
        if (start) mc.getSoundHandler()
            .playSound(sound);
    }

    @Override
    public void update() {
        if (--ticks < 3) volume *= .5F;
        if (ticks <= 0) donePlaying = true;
    }
}
