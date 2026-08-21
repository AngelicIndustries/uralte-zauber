package org.fentanylsolutions.uraltezauber.client.render;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.tileentity.TileEntity;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.tile.TileEntityPetrifiedStatue;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Renders the root statue segment as the captured mob's model tiled with stone. */
@SideOnly(Side.CLIENT)
public final class TileEntityPetrifiedStatueRenderer
    extends net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer {

    private static final Set<Class<?>> WARNED_RENDERERS = new HashSet<>();

    @Override
    public void renderTileEntityAt(TileEntity tileEntity, double x, double y, double z, float partialTicks) {
        TileEntityPetrifiedStatue statue = (TileEntityPetrifiedStatue) tileEntity;
        if (!statue.isInitialized() || statue.getPart() != 0) {
            return;
        }
        EntityLiving entity = statue.getDisplayEntity();
        if (entity == null) {
            return;
        }
        Render render = RenderManager.instance.getEntityRenderObject(entity);
        if (!(render instanceof RendererLivingEntity livingRenderer)) {
            if (render != null && WARNED_RENDERERS.add(render.getClass())) {
                UralteZauber.LOG.warn(
                    "Cannot draw petrified {} with non-living renderer {}",
                    entity.getClass()
                        .getName(),
                    render.getClass()
                        .getName());
            }
            return;
        }
        FrozenEntityRenderer.renderStone(entity, livingRenderer, x + 0.5, y, z + 0.5, partialTicks);
    }
}
