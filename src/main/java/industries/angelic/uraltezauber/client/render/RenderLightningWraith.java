package industries.angelic.uraltezauber.client.render;

import net.minecraft.client.model.ModelBlaze;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.common.entity.EntityLightningWraith;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Blaze-model lightning wraith renderer with the official summon animation, from white to the spell's colour. */
@SideOnly(Side.CLIENT)
public final class RenderLightningWraith extends RenderLiving {

    private static final int ANIMATION_TICKS = 19;
    private static final int HIDE_MODEL_TICKS = 9;
    private static final ResourceLocation TEXTURE = new ResourceLocation(
        UralteZauber.MODID,
        "textures/entity/lightning_wraith.png");
    private static final ResourceLocation[] SUMMON_OVERLAYS = new ResourceLocation[ANIMATION_TICKS];

    static {
        for (int frame = 0; frame < ANIMATION_TICKS; frame++) {
            SUMMON_OVERLAYS[frame] = new ResourceLocation(
                UralteZauber.MODID,
                "textures/entity/summon_overlay/summon_overlay_" + frame + ".png");
        }
    }

    public RenderLightningWraith() {
        super(new ModelBlaze(), 0.5F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }

    @Override
    protected void renderModel(EntityLivingBase entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch, float scale) {
        if (!(entity instanceof EntityLightningWraith wraith)) {
            super.renderModel(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
            return;
        }

        int frame = animationFrame(wraith);
        if (!hideMainModel(wraith)) {
            super.renderModel(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        } else {
            mainModel.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        }
        if (frame >= 0 && frame < ANIMATION_TICKS) {
            renderSummonOverlay(wraith, frame, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        }
    }

    private void renderSummonOverlay(EntityLightningWraith wraith, int frame, float limbSwing, float limbSwingAmount,
        float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        bindTexture(SUMMON_OVERLAYS[frame]);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        float progress = frame / (float) ANIMATION_TICKS;
        float[] colour = SpellColours.colour(SpellIds.SUMMON_LIGHTNING_WRAITH);
        GL11.glColor4f(
            1 + (colour[0] - 1) * progress,
            1 + (colour[1] - 1) * progress,
            1 + (colour[2] - 1) * progress,
            1);
        GL11.glDepthMask(true);

        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
        GL11.glScalef(mainModel.textureWidth / 32F, mainModel.textureHeight / 32F, 1);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);

        mainModel.setLivingAnimations(wraith, limbSwing, limbSwingAmount, 0);
        mainModel.render(wraith, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);

        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glPopMatrix();
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glDisable(GL11.GL_BLEND);
    }

    private static int animationFrame(EntityLightningWraith wraith) {
        int remaining = wraith.getRemainingLifetimeTicks();
        return remaining <= 0 ? -1 : Math.min(wraith.ticksExisted, Math.max(remaining - 1, 0));
    }

    private static boolean hideMainModel(EntityLightningWraith wraith) {
        int remaining = wraith.getRemainingLifetimeTicks();
        return remaining > 0 && (wraith.ticksExisted < HIDE_MODEL_TICKS || remaining < HIDE_MODEL_TICKS);
    }
}
