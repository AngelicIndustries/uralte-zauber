package industries.angelic.uraltezauber.client.render;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

/** Solid three-axis spark: a small lilac rim around a white core, unlit with correct scene depth. */
public final class RenderSpellShulkerBullet extends RenderUnlitCutoutProjectile {

    private static final ResourceLocation UNUSED = new ResourceLocation(
        "uraltezauber:textures/spells/shulker_bullet.png");
    private final ModelRenderer spark;

    public RenderSpellShulkerBullet() {
        spark = new ModelRenderer(new ModelBase() {});
        spark.addBox(-4, -1, -1, 8, 2, 2);
        spark.addBox(-1, -4, -1, 2, 8, 2);
        spark.addBox(-1, -1, -4, 2, 2, 8);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return UNUSED;
    }

    @Override
    protected void renderProjectile(Entity entity, float partial) {
        float time = entity.ticksExisted + partial;
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glRotatef(time * 6, 0, 1, 0);
        GL11.glRotatef((float) Math.sin(time * .1) * 25, 1, 0, 1);
        GL11.glColor4f(1, .94F, 1, 1);
        spark.render(.0625F);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL11.glDepthMask(false);
        float power = ProjectileScale.visible(entity) - 1;
        float halo = 1.5F + power * (.74F + .18F * (float) Math.sin(time * .7));
        GL11.glScalef(halo, halo, halo);
        GL11.glColor4f(.7F, .4F, .9F, .18F + power * .07F);
        spark.render(.0625F);
    }
}
