package org.fentanylsolutions.uraltezauber.client.particle;

import java.util.ArrayDeque;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;

import org.fentanylsolutions.uraltezauber.common.spell.Possession;
import org.fentanylsolutions.uraltezauber.common.spell.PossessionMovement;

/** Local movement now; authoritative snapshot plus replay of only unacknowledged inputs on correction. */
public final class PossessionPrediction {

    @com.github.bsideup.jabel.Desugar
    private record Frame(int sequence, PossessionMovement.Input input) {}

    private static final ArrayDeque<Frame> pending = new ArrayDeque<>();
    private static EntityLivingBase body;
    private static PossessionMovement.State state = new PossessionMovement.State();
    private static Frame current;
    private static int sequence, acknowledged = -1, simulated;
    private static PossessionMovement.Snapshot correction;
    private static PossessionMovement.Snapshot lastServerState;
    private static double offsetX, offsetY, offsetZ, previousOffsetX, previousOffsetY, previousOffsetZ;

    public static void reset() {
        if (body == null && current == null) return;
        if (body != null) {
            // Returning to observer interpolation must not leave locally simulated movement running underneath it.
            if (lastServerState != null) lastServerState.restore(body, state);
            body.setAIMoveSpeed(0);
            body.moveForward = body.moveStrafing = 0;
            body.motionX = body.motionY = body.motionZ = 0;
            body.setJumping(false);
            body.prevPosX = body.lastTickPosX = body.posX;
            body.prevPosY = body.lastTickPosY = body.posY;
            body.prevPosZ = body.lastTickPosZ = body.posZ;
        }
        body = null;
        current = null;
        correction = null;
        lastServerState = null;
        pending.clear();
        sequence = simulated = 0;
        acknowledged = -1;
        state = new PossessionMovement.State();
        offsetX = offsetY = offsetZ = previousOffsetX = previousOffsetY = previousOffsetZ = 0;
    }

    public static int input(float forward, float strafe, float yaw, float pitch, boolean jump) {
        var controlled = Possession.body(Minecraft.getMinecraft().thePlayer);
        if (controlled != body) {
            reset();
            body = controlled;
        }
        current = new Frame(++sequence, new PossessionMovement.Input(forward, strafe, yaw, pitch, jump));
        return sequence;
    }

    public static void receive(EntityLivingBase entity, int ack, PossessionMovement.Snapshot snapshot) {
        if (entity != body || ack < acknowledged || ack > sequence) return;
        acknowledged = ack;
        lastServerState = snapshot;
        correction = snapshot;
    }

    public static boolean controls(EntityLivingBase entity) {
        return entity == body && entity == Possession.body(Minecraft.getMinecraft().thePlayer);
    }

    public static boolean travel(EntityLivingBase entity) {
        if (!controls(entity) || current == null) return false;
        if (current.sequence > simulated) {
            previousOffsetX = offsetX;
            previousOffsetY = offsetY;
            previousOffsetZ = offsetZ;
            offsetX *= .5;
            offsetY *= .5;
            offsetZ *= .5;
        }
        if (correction != null) {
            double x = entity.posX, y = entity.posY, z = entity.posZ;
            correction.restore(entity, state);
            correction = null;
            while (!pending.isEmpty() && pending.peekFirst().sequence <= acknowledged) pending.removeFirst();
            for (var frame : pending) PossessionMovement.step(entity, frame.input, state);
            double dx = x - entity.posX, dy = y - entity.posY, dz = z - entity.posZ;
            if (dx * dx + dy * dy + dz * dz < 4) {
                // Physics is corrected immediately; only the camera eases the residual reconciliation error.
                // Do not smooth normal input movement or alter collision boxes to hide corrections.
                offsetX += dx;
                offsetY += dy;
                offsetZ += dz;
            } else {
                offsetX = offsetY = offsetZ = previousOffsetX = previousOffsetY = previousOffsetZ = 0;
                entity.prevPosX = entity.lastTickPosX = entity.posX;
                entity.prevPosY = entity.lastTickPosY = entity.posY;
                entity.prevPosZ = entity.lastTickPosZ = entity.posZ;
            }
        }
        if (current.sequence > simulated) {
            // Bound replay work to two seconds. Do not drift indefinitely if the server stops replying.
            if (current.sequence > acknowledged && pending.size() < 40) {
                PossessionMovement.step(entity, current.input, state);
                pending.addLast(current);
            }
            simulated = current.sequence;
        }
        return true;
    }

    public static void positionCamera(EntityLivingBase camera, EntityLivingBase controlled) {
        boolean predicting = controls(controlled);
        camera.setPosition(
            controlled.posX + (predicting ? offsetX : 0),
            controlled.boundingBox.minY + controlled.getEyeHeight() + (predicting ? offsetY : 0),
            controlled.posZ + (predicting ? offsetZ : 0));
        camera.prevPosX = camera.lastTickPosX = controlled.prevPosX + (predicting ? previousOffsetX : 0);
        camera.prevPosY = camera.lastTickPosY = controlled.prevPosY + controlled.getEyeHeight()
            - controlled.yOffset
            + (predicting ? previousOffsetY : 0);
        camera.prevPosZ = camera.lastTickPosZ = controlled.prevPosZ + (predicting ? previousOffsetZ : 0);
    }

    private PossessionPrediction() {}
}
