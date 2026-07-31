package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraftforge.client.event.RenderLivingEvent;

import org.fentanylsolutions.uraltezauber.common.statue.FrozenEntityState;
import org.fentanylsolutions.uraltezauber.common.statue.MultipartEntitySupport;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class FrozenEntityRenderHandler {

    public static final FrozenEntityRenderHandler INSTANCE = new FrozenEntityRenderHandler();

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onRenderLiving(RenderLivingEvent.Pre event) {
        net.minecraft.entity.EntityLivingBase owner = MultipartEntitySupport.resolveLivingOwner(event.entity);
        if (owner == null || !FrozenEntityState.isFrozen(owner)) {
            return;
        }
        MultipartEntitySupport.lockCapturedPart(event.entity);
        HydraFrozenRenderDiagnostics.logFirstRender(owner, event.entity, event.renderer, event.x, event.y, event.z);
        if (FrozenEntityRenderer.render(event.entity, event.renderer, event.x, event.y, event.z, 0)) {
            event.setCanceled(true);
        }
    }

    private FrozenEntityRenderHandler() {}
}
