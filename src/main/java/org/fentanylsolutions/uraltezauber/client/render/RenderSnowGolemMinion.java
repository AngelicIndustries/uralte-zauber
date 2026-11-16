package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.renderer.entity.RenderSnowMan;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntitySnowman;

import org.fentanylsolutions.uraltezauber.common.entity.EntitySnowGolemMinion;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Vanilla snow-golem renderer with one materialization fade for every part. */
@SideOnly(Side.CLIENT)
public final class RenderSnowGolemMinion extends RenderSnowMan {

    private static final int GL_CONSTANT_ALPHA = 0x8003;
    private static final int GL_ONE_MINUS_CONSTANT_ALPHA = 0x8004;

    @Override
    protected void renderModel(EntityLivingBase entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch, float scale) {
        if (!(entity instanceof EntitySnowGolemMinion minion)) {
            super.renderModel(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
            return;
        }

        float opacity = transitionOpacity(minion, ageInTicks - minion.ticksExisted);
        if (opacity >= 1) {
            super.renderModel(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
            return;
        }
        if (opacity <= 0) {
            mainModel.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
            return;
        }

        bindEntityTexture(entity);
        GL11.glPushAttrib(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_ENABLE_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glAlphaFunc(GL11.GL_GREATER, 1 / 255F);
        GL11.glColor4f(1, 1, 1, opacity);
        GL11.glDepthMask(true);
        mainModel.render(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        GL11.glPopAttrib();
    }

    @Override
    protected void renderEquippedItems(EntitySnowman snowman, float partialTicks) {
        if (!(snowman instanceof EntitySnowGolemMinion minion)) {
            super.renderEquippedItems(snowman, partialTicks);
            return;
        }

        float opacity = transitionOpacity(minion, partialTicks);
        if (opacity <= 0) {
            return;
        }
        if (opacity >= 1) {
            super.renderEquippedItems(snowman, partialTicks);
            return;
        }

        GL11.glPushAttrib(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_ENABLE_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        GL11.glEnable(GL11.GL_BLEND);
        GL14.glBlendColor(1, 1, 1, opacity);
        GL11.glBlendFunc(GL_CONSTANT_ALPHA, GL_ONE_MINUS_CONSTANT_ALPHA);
        GL11.glDepthMask(true);
        super.renderEquippedItems(snowman, partialTicks);
        GL11.glPopAttrib();
    }

    static float transitionOpacity(EntitySnowGolemMinion minion, float partialTicks) {
        int remainingTicks = minion.getRemainingLifetimeTicks();
        // Without a lifetime it never arrives or leaves, like the other minions (and in previews of the mob)
        if (remainingTicks <= 0) {
            return 1;
        }
        float arrival = Math.min(1, (minion.ticksExisted + partialTicks) / EntitySnowGolemMinion.TRANSITION_TICKS);
        float departure = Math
            .min(1, Math.max(0, remainingTicks - partialTicks) / EntitySnowGolemMinion.TRANSITION_TICKS);
        float progress = Math.min(arrival, departure);
        return progress * progress * (3 - 2 * progress);
    }
}
