package org.fentanylsolutions.uraltezauber.common.compat.twilightforest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;

import org.fentanylsolutions.uraltezauber.UralteZauber;

import twilightforest.entity.boss.EntityTFHydra;
import twilightforest.entity.boss.EntityTFHydraNeck;
import twilightforest.entity.boss.HydraHeadContainer;

/** Optional, version-pinned reconstruction of Twilight Forest's derived Hydra neck geometry. */
public final class TwilightForestHydraCompatibility {

    /**
     * Returns parts retained only by the head containers. Twilight Forest does not expose its neck pieces through
     * {@link EntityTFHydra#getParts()}, and they are not consistently present in the server world's entity list.
     */
    public static List<Entity> derivedParts(EntityLivingBase entity) {
        if (!(entity instanceof EntityTFHydra hydra) || hydra.hc == null) {
            return Collections.emptyList();
        }
        List<Entity> parts = new ArrayList<>(hydra.hc.length * 6);
        for (HydraHeadContainer head : hydra.hc) {
            if (head == null) {
                continue;
            }
            add(parts, head.headEntity);
            add(parts, head.necka);
            add(parts, head.neckb);
            add(parts, head.neckc);
            add(parts, head.neckd);
            add(parts, head.necke);
        }
        return parts;
    }

    public static boolean isHydra(EntityLivingBase entity) {
        return entity instanceof EntityTFHydra;
    }

    private static void add(List<Entity> parts, Entity part) {
        if (part != null && !part.isDead) {
            parts.add(part);
        }
    }

    public static void logCapturedPart(EntityLivingBase entity, Entity part, NBTTagCompound state) {
        if (!UralteZauber.isDebugMode() || !(entity instanceof EntityTFHydra hydra)) {
            return;
        }
        UralteZauber.debug(
            "[ICE_STATUE_HYDRA] stage=CAPTURE side={} worldTick={} ownerId={} part={} partId={} "
                + "pos=({},{},{}) prev=({},{},{}) last=({},{},{}) rot=({},{}) render=({},{}) "
                + "capturedPos=({},{},{}) capturedRot=({},{},{})",
            side(part),
            worldTime(part),
            hydra.getEntityId(),
            partName(hydra, part),
            part.getEntityId(),
            number(part.posX),
            number(part.posY),
            number(part.posZ),
            number(part.prevPosX),
            number(part.prevPosY),
            number(part.prevPosZ),
            number(part.lastTickPosX),
            number(part.lastTickPosY),
            number(part.lastTickPosZ),
            number(part.rotationYaw),
            number(part.rotationPitch),
            part instanceof EntityLivingBase living ? number(living.rotationYawHead) : "n/a",
            part instanceof EntityLivingBase living ? number(living.renderYawOffset) : "n/a",
            number(state.getDouble("x")),
            number(state.getDouble("y")),
            number(state.getDouble("z")),
            number(state.getFloat("yaw")),
            number(state.getFloat("headYaw")),
            number(state.getFloat("pitch")));
    }

    private static String partName(EntityTFHydra hydra, Entity part) {
        for (HydraHeadContainer head : hydra.hc) {
            if (head == null) {
                continue;
            }
            if (part == head.headEntity) return "head" + head.headNum;
            EntityTFHydraNeck[] necks = { head.necka, head.neckb, head.neckc, head.neckd, head.necke };
            for (int index = 0; index < necks.length; index++) {
                if (part == necks[index]) {
                    return "neck" + head.headNum + (char) ('a' + index);
                }
            }
        }
        return part.getClass()
            .getSimpleName();
    }

    private static String side(Entity entity) {
        return entity.worldObj != null && entity.worldObj.isRemote ? "CLIENT" : "SERVER";
    }

    private static long worldTime(Entity entity) {
        return entity.worldObj == null ? -1 : entity.worldObj.getTotalWorldTime();
    }

    private static String number(double value) {
        return String.format(java.util.Locale.ROOT, "%.4f", value);
    }

    private TwilightForestHydraCompatibility() {}
}
