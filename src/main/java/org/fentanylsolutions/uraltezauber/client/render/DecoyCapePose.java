package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.entity.player.EntityPlayer;

/** Tick-based cape lag for a render-only player, without running player logic. */
final class DecoyCapePose {

    private DecoyCapePose() {}

    static void update(EntityPlayer player, float walkAmount, boolean reset) {
        // RenderPlayer subtracts player position from these six chasing-position
        // fields. Leaving them at zero makes the cape depend on world coordinates.
        if (reset || Math.abs(player.posX - player.field_71094_bP) > 10
            || Math.abs(player.posY - player.field_71095_bQ) > 10
            || Math.abs(player.posZ - player.field_71085_bR) > 10) {
            player.field_71091_bM = player.field_71094_bP = player.posX;
            player.field_71096_bN = player.field_71095_bQ = player.posY;
            player.field_71097_bO = player.field_71085_bR = player.posZ;
            player.prevCameraYaw = player.cameraYaw = 0;
            return;
        }
        player.field_71091_bM = player.field_71094_bP;
        player.field_71096_bN = player.field_71095_bQ;
        player.field_71097_bO = player.field_71085_bR;
        player.field_71094_bP = follow(player.field_71094_bP, player.posX);
        player.field_71095_bQ = follow(player.field_71095_bQ, player.posY);
        player.field_71085_bR = follow(player.field_71085_bR, player.posZ);
        player.prevCameraYaw = player.cameraYaw;
        player.cameraYaw += (Math.min(0.1F, Math.max(0, walkAmount) * 0.1F) - player.cameraYaw) * 0.4F;
    }

    static double follow(double chasingPosition, double position) {
        return chasingPosition + (position - chasingPosition) * 0.25;
    }
}
