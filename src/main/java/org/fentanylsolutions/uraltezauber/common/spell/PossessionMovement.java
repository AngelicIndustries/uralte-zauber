package org.fentanylsolutions.uraltezauber.common.spell;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.uraltezauber.common.effect.PotionParalysis;
import org.fentanylsolutions.uraltezauber.common.statue.FrozenEntityState;

/** Identical bounded physics on server and predicting client. No attacks or inventory actions are replayed. */
public final class PossessionMovement {

    @com.github.bsideup.jabel.Desugar
    public record Input(float forward, float strafe, float yaw, float pitch, boolean jump) {}

    public static final class State {

        public int jumpCooldown;
    }

    @com.github.bsideup.jabel.Desugar
    public record Snapshot(double x, double y, double z, double mx, double my, double mz, boolean grounded,
        boolean collided, int jumpCooldown, float fallDistance) {

        public static Snapshot capture(EntityLivingBase body, State state) {
            return new Snapshot(
                body.posX,
                body.posY,
                body.posZ,
                body.motionX,
                body.motionY,
                body.motionZ,
                body.onGround,
                body.isCollidedHorizontally,
                state.jumpCooldown,
                body.fallDistance);
        }

        public void restore(EntityLivingBase body, State state) {
            body.setPosition(x, y, z);
            body.motionX = mx;
            body.motionY = my;
            body.motionZ = mz;
            body.onGround = grounded;
            body.isCollidedHorizontally = collided;
            body.fallDistance = fallDistance;
            state.jumpCooldown = jumpCooldown;
        }
    }

    public static float inputScale(EntityLivingBase body, float forward, float strafe) {
        // EntityMoveHelper/setAIMoveSpeed normally scales moveForward as well as acceleration.
        // A normalized player direction must retain that mob input magnitude, including diagonals.
        double speed = Math.min(
            1,
            Math.max(
                0,
                body.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .getAttributeValue()));
        return (float) (speed * .98 / Math.max(1, Math.sqrt(forward * forward + strafe * strafe)));
    }

    public static net.minecraft.util.Vec3 flightDirection(float forward, float strafe, float yaw, float pitch,
        boolean up) {
        double y = Math.toRadians(yaw), p = Math.toRadians(pitch);
        double x = strafe * Math.cos(y) - forward * Math.sin(y) * Math.cos(p);
        double z = strafe * Math.sin(y) + forward * Math.cos(y) * Math.cos(p);
        double vertical = (up ? 1 : 0) - forward * Math.sin(p);
        double length = Math.max(1, Math.sqrt(x * x + vertical * vertical + z * z));
        return net.minecraft.util.Vec3.createVectorHelper(x / length, vertical / length, z / length);
    }

    public static void step(EntityLivingBase body, Input input, State state) {
        boolean stopped = !body.isEntityAlive() || PotionParalysis.active(body) || FrozenEntityState.isFrozen(body);
        float scale = inputScale(body, input.forward, input.strafe);
        body.moveForward = stopped ? 0 : input.forward * scale;
        body.moveStrafing = stopped ? 0 : input.strafe * scale;
        body.rotationYaw = body.rotationYawHead = body.renderYawOffset = input.yaw;
        body.rotationPitch = input.pitch;
        boolean jump = !stopped && input.jump;
        boolean flying = Possession.flies(body), water = body.isInWater(), lava = body.handleLavaMovement();
        boolean liquid = water || lava;
        double speed = Math.min(
            1,
            Math.max(
                0,
                body.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .getAttributeValue()));
        if (state.jumpCooldown > 0) state.jumpCooldown--;
        if (!jump) state.jumpCooldown = 0;
        if (Math.abs(body.motionX) < .005) body.motionX = 0;
        if (Math.abs(body.motionY) < .005) body.motionY = 0;
        if (Math.abs(body.motionZ) < .005) body.motionZ = 0;
        if (jump && !flying) {
            if (liquid) body.motionY += .04;
            else if (body.onGround && state.jumpCooldown == 0) {
                ((org.fentanylsolutions.uraltezauber.mixininterfaces.IPossessionJump) body)
                    .uraltezauber$possessionJump();
                state.jumpCooldown = 10;
            }
        }
        float friction = body.onGround ? body.worldObj.getBlock(
            MathHelper.floor_double(body.posX),
            MathHelper.floor_double(body.boundingBox.minY) - 1,
            MathHelper.floor_double(body.posZ)).slipperiness * .91F : .91F;
        if (flying) {
            // Flying entities do not use the ground AI's double speed scaling. Apply the same response on all axes.
            var direction = flightDirection(
                stopped ? 0 : input.forward,
                stopped ? 0 : input.strafe,
                input.yaw,
                input.pitch,
                jump);
            double flightSpeed = Math.min(.6, speed * 2);
            body.motionX += (direction.xCoord * flightSpeed - body.motionX) * .35;
            body.motionY += (direction.yCoord * flightSpeed - body.motionY) * .35;
            body.motionZ += (direction.zCoord * flightSpeed - body.motionZ) * .35;
            body.fallDistance = 0;
            body.moveEntity(body.motionX, body.motionY, body.motionZ);
            return;
        }
        float acceleration = flying ? (float) (speed * .3)
            : liquid ? (water ? .04F : .02F)
                : body.onGround ? (float) (speed * .16277136 / (friction * friction * friction)) : .02F;
        body.moveFlying(body.moveStrafing, body.moveForward, acceleration);
        if (body instanceof EntitySpider && body.isCollidedHorizontally) {
            body.motionY = .2;
            body.fallDistance = 0;
        }
        body.moveEntity(body.motionX, body.motionY, body.motionZ);
        double drag = flying || water ? .8 : lava ? .5 : friction;
        body.motionX *= drag;
        body.motionZ *= drag;
        if (!flying) body.motionY = liquid ? body.motionY * drag - .02 : (body.motionY - .08) * .98;
        if (body instanceof EntityChicken && body.motionY < 0) body.motionY *= .6;
    }

    private PossessionMovement() {}
}
