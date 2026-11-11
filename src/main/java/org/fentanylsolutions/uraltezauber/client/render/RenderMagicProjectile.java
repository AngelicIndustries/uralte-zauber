package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Original camera-facing fire projectile artwork, unlit with and without shaders. */
@SideOnly(Side.CLIENT)
public final class RenderMagicProjectile extends RenderUnlitCutoutProjectile {

    private final float scale;
    private final ResourceLocation texture;
    private final boolean sizedByDamage;

    public RenderMagicProjectile(float scale, ResourceLocation texture) {
        this(scale, texture, false);
    }

    /** With {@code sizedByDamage}, a fireball looks as big as it was charged. */
    public RenderMagicProjectile(float scale, ResourceLocation texture, boolean sizedByDamage) {
        this.scale = scale;
        this.texture = texture;
        this.sizedByDamage = sizedByDamage;
    }

    @Override
    protected void renderProjectile(Entity entity, float partialTicks) {
        float size = scale;
        if (sizedByDamage
            && entity instanceof org.fentanylsolutions.uraltezauber.common.entity.EntityMagicFireball fireball)
            size *= (float) org.fentanylsolutions.uraltezauber.common.magic.FireballChannel
                .sizeFor(fireball.getSpellDamage());
        GL11.glScalef(size, size, size);
        GL11.glRotatef(180 - renderManager.playerViewY, 0, 1, 0);
        float pitch = Minecraft.getMinecraft().gameSettings.thirdPersonView == 2 ? renderManager.playerViewX
            : -renderManager.playerViewX;
        GL11.glRotatef(pitch, 1, 0, 0);

        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.setColorRGBA_F(1, 1, 1, 1);
        tessellator.addVertexWithUV(-0.5, -0.25, 0, 0, 1);
        tessellator.addVertexWithUV(0.5, -0.25, 0, 1, 1);
        tessellator.addVertexWithUV(0.5, 0.75, 0, 1, 0);
        tessellator.addVertexWithUV(-0.5, 0.75, 0, 0, 0);
        tessellator.draw();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return texture;
    }
}
