package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.renderer.entity.RenderZombie;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.compat.etfuturum.EtFuturumAssets;
import org.fentanylsolutions.uraltezauber.common.entity.EntityZombieMinion;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Vanilla zombie renderer with the official 19-frame summon overlay.
 */
@SideOnly(Side.CLIENT)
public final class RenderZombieMinion extends RenderZombie {

    private static final int ANIMATION_TICKS = 19;
    private static final int HIDE_MODEL_TICKS = 9;
    private static final ResourceLocation[] SUMMON_OVERLAYS = new ResourceLocation[ANIMATION_TICKS];

    static {
        for (int frame = 0; frame < ANIMATION_TICKS; frame++) {
            SUMMON_OVERLAYS[frame] = new ResourceLocation(
                UralteZauber.MODID,
                "textures/entity/summon_overlay/summon_overlay_" + frame + ".png");
        }
    }

    public RenderZombieMinion() {
        func_82421_b();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        if (entity instanceof EntityZombieMinion minion
            && minion.getMinionVariant() == EntityZombieMinion.Variant.HUSK) {
            return EtFuturumAssets.HUSK_TEXTURE;
        }
        return super.getEntityTexture(entity);
    }

    @Override
    protected void preRenderCallback(EntityLivingBase entity, float partialTicks) {
        super.preRenderCallback(entity, partialTicks);
        if (entity instanceof EntityZombieMinion minion
            && minion.getMinionVariant() == EntityZombieMinion.Variant.HUSK) {
            GL11.glScalef(1.1F, 1.1F, 1.1F);
        }
    }

    @Override
    protected void renderModel(EntityLivingBase entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch, float scale) {
        if (!(entity instanceof EntityZombieMinion minion)) {
            super.renderModel(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
            return;
        }

        int frame = animationFrame(minion);
        if (!hideMainModel(minion)) {
            super.renderModel(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        } else {
            mainModel.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        }
        if (frame >= 0 && frame < ANIMATION_TICKS) {
            renderSummonOverlay(minion, frame, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        }
    }

    private void renderSummonOverlay(EntityZombieMinion minion, int frame, float limbSwing, float limbSwingAmount,
        float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        bindTexture(SUMMON_OVERLAYS[frame]);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(0, 0, 0, 1);
        GL11.glDepthMask(true);

        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
        GL11.glScalef(2, 1, 1);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);

        mainModel.setLivingAnimations(minion, limbSwing, limbSwingAmount, 0);
        mainModel.render(minion, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);

        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glPopMatrix();
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glDisable(GL11.GL_BLEND);
    }

    private static int animationFrame(EntityZombieMinion minion) {
        int remaining = minion.getRemainingLifetimeTicks();
        if (remaining <= 0) {
            return -1;
        }
        return Math.min(minion.ticksExisted, Math.max(remaining - 1, 0));
    }

    private static boolean hideMainModel(EntityZombieMinion minion) {
        int remaining = minion.getRemainingLifetimeTicks();
        return remaining > 0 && (minion.ticksExisted < HIDE_MODEL_TICKS || remaining < HIDE_MODEL_TICKS);
    }
}
