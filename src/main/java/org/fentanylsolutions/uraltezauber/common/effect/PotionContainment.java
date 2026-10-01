package org.fentanylsolutions.uraltezauber.common.effect;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.attributes.BaseAttributeMap;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;

import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

public final class PotionContainment extends PotionSynchronizedMagic {

    private static final String KEY = "uraltezauberContainmentAnchor";

    public PotionContainment(int id) {
        super(id, true, 0x7988cc, "containment");
    }

    public static double radius(int amplifier) {
        return Math.max(1, 15 - Math.max(0, (double) amplifier) * 4);
    }

    public static Vec3 anchor(EntityLivingBase target) {
        if (!target.getEntityData()
            .hasKey(KEY, 10)) return null;
        var tag = target.getEntityData()
            .getCompoundTag(KEY);
        double x = tag.getDouble("x"), y = tag.getDouble("y"), z = tag.getDouble("z");
        return Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z) ? Vec3.createVectorHelper(x, y, z) : null;
    }

    public static void setAnchor(EntityLivingBase target, double x, double y, double z) {
        var tag = new NBTTagCompound();
        tag.setDouble("x", x);
        tag.setDouble("y", y);
        tag.setDouble("z", z);
        target.getEntityData()
            .setTag(KEY, tag);
    }

    @Override
    public void applyAttributesModifiersToEntity(EntityLivingBase target, BaseAttributeMap attributes, int amplifier) {
        if (!target.worldObj.isRemote && anchor(target) == null) setAnchor(
            target,
            Math.floor(target.posX - .5) + .5,
            Math.floor(target.boundingBox.minY - .5) + .5,
            Math.floor(target.posZ - .5) + .5);
        super.applyAttributesModifiersToEntity(target, attributes, amplifier);
        sync(target);
    }

    @Override
    public void removeAttributesModifiersFromEntity(EntityLivingBase target, BaseAttributeMap attributes,
        int amplifier) {
        if (!target.isPotionActive(this)) target.getEntityData()
            .removeTag(KEY);
        super.removeAttributesModifiersFromEntity(target, attributes, amplifier);
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
    }

    @Override
    public void performEffect(EntityLivingBase target, int amplifier) {
        Vec3 center = anchor(target);
        if (center == null) {
            if (target.worldObj.isRemote) return; // Wait for authoritative anchor; never invent one on a tracked
                                                  // client.
            setAnchor(
                target,
                Math.floor(target.posX - .5) + .5,
                Math.floor(target.boundingBox.minY - .5) + .5,
                Math.floor(target.posZ - .5) + .5);
            center = anchor(target);
            sync(target);
        }
        if (!target.worldObj.isRemote && target.ticksExisted % 20 == 0) sync(target); // Includes login/reconnect with a
                                                                                      // saved effect.
        double r = radius(amplifier);
        double dx = correction(target.boundingBox.minX, target.boundingBox.maxX, center.xCoord, r);
        double dy = correction(target.boundingBox.minY, target.boundingBox.maxY, center.yCoord, r);
        double dz = correction(target.boundingBox.minZ, target.boundingBox.maxZ, center.zCoord, r);
        if (dx != 0 || dy != 0 || dz != 0) {
            target.motionX += dx * .15;
            target.motionY += dy * .15 + (target.isInWater() ? .02 : .08);
            target.motionZ += dz * .15;
            target.fallDistance = 0;
            target.velocityChanged = true;
        }
    }

    public static double correction(double min, double max, double center, double radius) {
        if (max - min > radius * 2) return Math.signum(center - (min + max) / 2);
        return min < center - radius ? 1 : max > center + radius ? -1 : 0;
    }

    private static void sync(EntityLivingBase target) {
        if (target instanceof EntityPlayerMP player && target.worldObj instanceof net.minecraft.world.WorldServer
            && player.playerNetServerHandler != null) {
            Vec3 center = anchor(target);
            if (center != null) UralteZauberNetwork.sendContainmentAnchor(player, center);
        }
    }

    @SubscribeEvent
    public void cleanup(LivingEvent.LivingUpdateEvent event) {
        if (event.entityLiving.ticksExisted % 20 == 0 && !event.entityLiving.isPotionActive(this))
            event.entityLiving.getEntityData()
                .removeTag(KEY);
    }
}
