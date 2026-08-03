package org.fentanylsolutions.uraltezauber.client.entity;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.client.render.WandCastingAnimations;
import org.fentanylsolutions.uraltezauber.client.render.WandCastingDiagnostics;
import org.fentanylsolutions.uraltezauber.common.casting.RayCasting;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandCompat;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class EntityLightningArcFX extends Entity {

    private static final int LIFETIME = 3;
    private static final int FULL_BRIGHTNESS = 0xF000F0;

    private final Entity target;
    private final Vec3 fixedEnd;
    private final EntityLivingBase trackedCaster;
    private final double trackedDistance;
    private final long visualSeed;

    public EntityLightningArcFX(World world, Vec3 origin, Vec3 end, Entity target) {
        this(world, origin, end, target, null, origin.distanceTo(end));
    }

    public EntityLightningArcFX(World world, Vec3 origin, Vec3 end, Entity target, EntityLivingBase trackedCaster,
        double trackedDistance) {
        super(world);
        this.target = target;
        fixedEnd = copy(end);
        this.trackedCaster = trackedCaster;
        this.trackedDistance = trackedCaster == null ? trackedDistance
            : RayCasting.visualOrigin(trackedCaster)
                .distanceTo(end);
        visualSeed = rand.nextLong();
        ignoreFrustumCheck = true;
        setSize(0, 0);
        setPosition(origin.xCoord, origin.yCoord, origin.zCoord);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (ticksExisted >= LIFETIME) {
            setDead();
        }
    }

    public Vec3 getRenderStart() {
        if (trackedCaster == null || trackedCaster.isDead) {
            return Vec3.createVectorHelper(posX, posY, posZ);
        }
        if (trackedCaster == Minecraft.getMinecraft().thePlayer) {
            if (Minecraft.getMinecraft().gameSettings.thirdPersonView == 0) {
                return WandCastingAnimations.firstPersonRayOrigin(
                    Minecraft.getMinecraft().thePlayer,
                    PlayerHandCompat.getActiveHand(Minecraft.getMinecraft().thePlayer));
            }
            Vec3 tip = WandCastingDiagnostics
                .latestRenderedTip(Minecraft.getMinecraft().thePlayer, SpellIds.LIGHTNING_RAY);
            if (tip != null) {
                return tip;
            }
        }
        return RayCasting.visualOrigin(trackedCaster);
    }

    public Vec3 getRenderEnd(float partialTicks) {
        if (target == null || target.isDead) {
            if (trackedCaster == null || trackedCaster.isDead) {
                return copy(fixedEnd);
            }
            Vec3 aimOrigin = RayCasting.visualOrigin(trackedCaster);
            Vec3 look = trackedCaster.getLookVec()
                .normalize();
            return aimOrigin
                .addVector(look.xCoord * trackedDistance, look.yCoord * trackedDistance, look.zCoord * trackedDistance);
        }
        return Vec3.createVectorHelper(
            target.prevPosX + (target.posX - target.prevPosX) * partialTicks,
            target.prevPosY + (target.posY - target.prevPosY) * partialTicks + target.height / 2,
            target.prevPosZ + (target.posZ - target.prevPosZ) * partialTicks);
    }

    public long getVisualSeed() {
        return visualSeed;
    }

    @Override
    public boolean isInRangeToRenderDist(double distance) {
        return true;
    }

    @Override
    public int getBrightnessForRender(float partialTicks) {
        return FULL_BRIGHTNESS;
    }

    @Override
    protected void entityInit() {}

    @Override
    protected void readEntityFromNBT(NBTTagCompound compound) {}

    @Override
    protected void writeEntityToNBT(NBTTagCompound compound) {}

    private static Vec3 copy(Vec3 vector) {
        return Vec3.createVectorHelper(vector.xCoord, vector.yCoord, vector.zCoord);
    }
}
