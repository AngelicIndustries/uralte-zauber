package industries.angelic.uraltezauber.client.render;

import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import industries.angelic.uraltezauber.common.entity.EntityVexMinion;

public final class RenderVexMinion extends RenderBiped {

    private static final ResourceLocation NORMAL = new ResourceLocation("uraltezauber:textures/entity/vex.png");
    private static final ResourceLocation CHARGING = new ResourceLocation(
        "uraltezauber:textures/entity/vex_charging.png");

    public RenderVexMinion() {
        super(new ModelVexMinion(), .3F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return ((EntityVexMinion) entity).isCharging() ? CHARGING : NORMAL;
    }

    @Override
    protected void preRenderCallback(EntityLivingBase entity, float partial) {
        GL11.glScalef(.4F, .4F, .4F);
    }
}
