package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;

import org.fentanylsolutions.uraltezauber.common.entity.EntityVexMinion;

/** Independently authored 1.7 biped adapter for the original 64x64 Vex texture layout. */
public final class ModelVexMinion extends ModelBiped {

    private final ModelRenderer leftWing, rightWing;

    public ModelVexMinion() {
        super(0, 0, 64, 64);
        bipedLeftLeg.showModel = false;
        bipedHeadwear.showModel = false;
        bipedRightLeg = new ModelRenderer(this, 32, 0);
        bipedRightLeg.addBox(-1, -1, -2, 6, 10, 4);
        bipedRightLeg.setRotationPoint(-1.9F, 12, 0);
        leftWing = new ModelRenderer(this, 0, 32);
        leftWing.addBox(-20, 0, 0, 20, 12, 1);
        rightWing = new ModelRenderer(this, 0, 32);
        rightWing.mirror = true;
        rightWing.addBox(0, 0, 0, 20, 12, 1);
    }

    @Override
    public void setRotationAngles(float walk, float amount, float age, float yaw, float pitch, float scale,
        Entity entity) {
        super.setRotationAngles(walk, amount, age, yaw, pitch, scale, entity);
        if (entity instanceof EntityVexMinion vex && vex.isCharging()) bipedRightArm.rotateAngleX = 3.7699113F;
        bipedRightLeg.rotateAngleX += .62831855F;
        leftWing.setRotationPoint(0, 1, 2);
        rightWing.setRotationPoint(0, 1, 2);
        leftWing.rotateAngleX = rightWing.rotateAngleX = .47123894F;
        leftWing.rotateAngleZ = .47123894F;
        rightWing.rotateAngleZ = -.47123894F;
        leftWing.rotateAngleY = .47123894F + (float) Math.cos(age * .8) * .15707963F;
        rightWing.rotateAngleY = -leftWing.rotateAngleY;
    }

    @Override
    public void render(Entity entity, float walk, float amount, float age, float yaw, float pitch, float scale) {
        super.render(entity, walk, amount, age, yaw, pitch, scale);
        leftWing.render(scale);
        rightWing.render(scale);
    }
}
