package org.fentanylsolutions.uraltezauber.client.render;

import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.entity.EntityLivingBase;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.statue.FrozenEntityState;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** One render-coordinate sample per Hydra part and freeze, enabled only by the ordinary debug switch. */
@SideOnly(Side.CLIENT)
final class HydraFrozenRenderDiagnostics {

    private static final String HYDRA_CLASS = "twilightforest.entity.boss.EntityTFHydra";
    private static final Map<EntityLivingBase, Long> LOGGED_FREEZES = Collections.synchronizedMap(new WeakHashMap<>());

    static void logFirstRender(EntityLivingBase owner, EntityLivingBase part, RendererLivingEntity renderer, double x,
        double y, double z) {
        if (!UralteZauber.isDebugMode() || !HYDRA_CLASS.equals(
            owner.getClass()
                .getName())) {
            return;
        }
        long freezeId = FrozenEntityState.snapshot(owner)
            .expiresAt();
        Long previous = LOGGED_FREEZES.put(part, freezeId);
        if (previous != null && previous.longValue() == freezeId) {
            return;
        }
        UralteZauber.debug(
            "[ICE_STATUE_HYDRA] stage=FIRST_RENDER ownerId={} part={} partId={} renderer={} freezeId={} "
                + "event=({},{},{}) world=({},{},{}) prev=({},{},{}) last=({},{},{}) "
                + "camera=({},{},{}) eventMinusCurrent=({},{},{}) rot=({},{}) render=({},{})",
            owner.getEntityId(),
            part.getClass()
                .getSimpleName(),
            part.getEntityId(),
            renderer.getClass()
                .getName(),
            freezeId,
            number(x),
            number(y),
            number(z),
            number(part.posX),
            number(part.posY),
            number(part.posZ),
            number(part.prevPosX),
            number(part.prevPosY),
            number(part.prevPosZ),
            number(part.lastTickPosX),
            number(part.lastTickPosY),
            number(part.lastTickPosZ),
            number(RenderManager.renderPosX),
            number(RenderManager.renderPosY),
            number(RenderManager.renderPosZ),
            number(x - (part.posX - RenderManager.renderPosX)),
            number(y - (part.posY - RenderManager.renderPosY)),
            number(z - (part.posZ - RenderManager.renderPosZ)),
            number(part.rotationYaw),
            number(part.rotationPitch),
            number(part.rotationYawHead),
            number(part.renderYawOffset));
    }

    private static String number(double value) {
        return String.format(Locale.ROOT, "%.4f", value);
    }

    private HydraFrozenRenderDiagnostics() {}
}
