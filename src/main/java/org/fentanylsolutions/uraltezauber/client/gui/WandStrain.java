package org.fentanylsolutions.uraltezauber.client.gui;

import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.client.input.ChannelControls;
import org.fentanylsolutions.uraltezauber.client.render.WandCastingDiagnostics;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandCompat;
import org.fentanylsolutions.uraltezauber.common.magic.MagicChanneling;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * The wand's own warning that its spell is tuned past what it carries: wisps of smoke from its tip while a cast would
 * choke it, thicker the further past, and sparks and embers among them once it would burst. Nothing shows for a cast
 * that would draw no mana at all.
 */
public final class WandStrain {

    private static final WandStrain INSTANCE = new WandStrain();
    private final Random random = new Random();

    public static void init() {
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getMinecraft();
        EntityPlayer player = minecraft.thePlayer;
        if (player == null || minecraft.theWorld == null || minecraft.isGamePaused()) return;
        ChannelPreview preview = ChannelPreview.current();
        if (preview == null || !preview.draws()) return;
        double strain = preview.wandStrain();
        if (strain <= 1) return;
        Vec3 tip = tip(player, preview);
        World world = minecraft.theWorld;
        double bursting = MagicChanneling.wandBurstsAt();
        if (strain <= bursting) {
            // Choking: a wisp now and then, more often the nearer it is to bursting
            double near = (strain - 1) / Math.max(1.0E-9, bursting - 1);
            if (random.nextDouble() < 0.25 + 0.6 * near) smoke(world, tip, "smoke", 0.015);
            return;
        }
        smoke(world, tip, "largesmoke", 0.02);
        if (random.nextBoolean()) smoke(world, tip, "smoke", 0.03);
        int sparks = 1 + random.nextInt(2);
        for (int i = 0; i < sparks; i++) world.spawnParticle(
            "flame",
            tip.xCoord + jitter(0.06),
            tip.yCoord + jitter(0.06),
            tip.zCoord + jitter(0.06),
            jitter(0.04),
            0.01 + random.nextDouble() * 0.03,
            jitter(0.04));
        if (random.nextInt(5) == 0) world.spawnParticle("lava", tip.xCoord, tip.yCoord, tip.zCoord, 0, 0, 0);
    }

    private void smoke(World world, Vec3 tip, String particle, double rise) {
        world.spawnParticle(
            particle,
            tip.xCoord + jitter(0.04),
            tip.yCoord + jitter(0.04),
            tip.zCoord + jitter(0.04),
            jitter(0.006),
            rise,
            jitter(0.006));
    }

    private double jitter(double size) {
        return (random.nextDouble() - 0.5) * 2 * size;
    }

    /** Where the wand's tip was last drawn, or a little ahead of the player's eyes if it was not. */
    private static Vec3 tip(EntityPlayer player, ChannelPreview preview) {
        Vec3 drawn = WandCastingDiagnostics.latestRenderedTip(
            player,
            preview.definition.getId(),
            ChannelControls.wand() == null ? null : PlayerHandCompat.getPreferredWandHand(player));
        if (drawn != null) return drawn;
        Vec3 look = player.getLookVec();
        return Vec3.createVectorHelper(
            player.posX + look.xCoord * 0.7,
            player.posY + look.yCoord * 0.7 - 0.15,
            player.posZ + look.zCoord * 0.7);
    }

    private WandStrain() {}
}
