package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.entity.player.EntityPlayer;

import org.fentanylsolutions.uraltezauber.common.spell.Possession;
import org.lwjgl.opengl.GL11;

public final class PossessionPose {

    public static void suspend(EntityPlayer player, float partial) {
        double time = player.ticksExisted + partial;
        GL11.glTranslated(0, .42 + Math.sin(time * .035) * .045, 0);
        GL11.glTranslated(0, 1, 0);
        GL11.glRotatef(-18 + (float) Math.sin(time * .025) * 2, 1, 0, 0);
        GL11.glTranslated(0, -1, 0);
    }

    public static void apply(ModelBiped model, EntityPlayer player, float time) {
        if (!Possession.active(player)) return;
        float drift = (float) Math.sin(time * .035), sway = (float) Math.sin(time * .027 + 1.4);
        model.bipedHead.rotateAngleX = -.7F + drift * .04F;
        model.bipedHead.rotateAngleY = sway * .035F;
        model.bipedHeadwear.rotateAngleX = model.bipedHead.rotateAngleX;
        model.bipedHeadwear.rotateAngleY = model.bipedHead.rotateAngleY;
        model.bipedBody.rotateAngleX = model.bipedBody.rotateAngleY = 0;
        model.bipedRightArm.rotateAngleX = -.18F + drift * .09F;
        model.bipedLeftArm.rotateAngleX = -.22F - drift * .08F;
        model.bipedRightArm.rotateAngleY = model.bipedLeftArm.rotateAngleY = 0;
        model.bipedRightArm.rotateAngleZ = .24F + sway * .06F;
        model.bipedLeftArm.rotateAngleZ = -.28F + sway * .05F;
        model.bipedRightLeg.rotateAngleX = .12F + sway * .07F;
        model.bipedLeftLeg.rotateAngleX = .20F - sway * .06F;
        model.bipedRightLeg.rotateAngleY = model.bipedLeftLeg.rotateAngleY = 0;
        model.bipedRightLeg.rotateAngleZ = .07F;
        model.bipedLeftLeg.rotateAngleZ = -.08F;
    }

    private PossessionPose() {}
}
