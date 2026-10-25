package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.config.ClientConfig;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** A bounded, render-only impact pulse: never modifies aim, player rotation, or movement packets. */
@SideOnly(Side.CLIENT)
public final class HammerImpactShake {

    private static final HammerImpactShake INSTANCE = new HammerImpactShake();
    private static final int DURATION_TICKS = 12;
    private World world;
    private int remainingTicks;

    public static void init() {
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
    }

    public static void play(double x, double y, double z) {
        var mc = Minecraft.getMinecraft();
        if (!ClientConfig.enableScreenShake || mc.theWorld == null
            || mc.thePlayer == null
            || mc.thePlayer.getDistanceSq(x, y, z) > 100) return;
        INSTANCE.world = mc.theWorld;
        INSTANCE.remainingTicks = DURATION_TICKS;
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getMinecraft();
        if (!ClientConfig.enableScreenShake || world != mc.theWorld || mc.theWorld == null) {
            world = null;
            remainingTicks = 0;
        } else if (!mc.isGamePaused() && remainingTicks > 0) {
            remainingTicks--;
        }
    }

    public static void applyCamera(float partial) {
        if (!ClientConfig.enableScreenShake || INSTANCE.remainingTicks <= 0
            || INSTANCE.world != Minecraft.getMinecraft().theWorld
            || ShaderPackCompatibility.isShadowPass()) return;
        GL11.glRotatef(pitchAtAge(DURATION_TICKS - INSTANCE.remainingTicks + partial), 1, 0, 0);
    }

    static float pitchAtAge(float age) {
        if (!Float.isFinite(age) || age < 0 || age >= DURATION_TICKS) return 0;
        int tick = (int) age;
        return tickPitch(tick) + (tickPitch(tick + 1) - tickPitch(tick)) * (age - tick);
    }

    private static float tickPitch(int tick) {
        // Reference intensity 6 yields +/-3 degrees initially, decaying by .5 every pair of ticks.
        return (tick % 2 == 0 ? -1 : 1) * (3 - .5F * (tick / 2));
    }

    private HammerImpactShake() {}
}
