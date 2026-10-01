package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;

import org.fentanylsolutions.uraltezauber.common.entity.EntityIceGiant;

/** 1.7 model API adaptation of Wizardry Redux's GPLv3 IceGiantModel; see ASSET_SOURCES.md. */
public final class ModelIceGiant extends ModelBase {

    private final ModelRenderer head, body, rightArm, leftArm, leftLeg, rightLeg;
    private float attackPartial;

    public ModelIceGiant() {
        textureWidth = 128;
        textureHeight = 128;
        head = new ModelRenderer(this);
        head.setTextureOffset(0, 10)
            .addBox(-6.0F, -14.0F, -6.5F, 12, 12, 12);
        head.setRotationPoint(0.0F, -7.0F, -1.0F);
        ModelRenderer headSpike1 = new ModelRenderer(this);
        headSpike1.setTextureOffset(0, 0)
            .addBox(-4.0F, -4.0F, 0.0F, 4, 4, 4);
        headSpike1.setRotationPoint(-4.0F, -10.0F, -5.0F);
        headSpike1.rotateAngleX = -0.1047198F;
        headSpike1.rotateAngleY = -0.5235988F;
        headSpike1.rotateAngleZ = 0.9599311F;
        head.addChild(headSpike1);
        ModelRenderer headSpike2 = new ModelRenderer(this);
        headSpike2.setTextureOffset(0, 0)
            .addBox(0.0F, -4.0F, 0.0F, 4, 4, 4);
        headSpike2.setRotationPoint(4.0F, -16.0F, 0.0F);
        headSpike2.rotateAngleX = 0.5585054F;
        headSpike2.rotateAngleY = 0.9250245F;
        headSpike2.rotateAngleZ = -0.5235988F;
        head.addChild(headSpike2);
        ModelRenderer headSpike3 = new ModelRenderer(this);
        headSpike3.setTextureOffset(0, 0)
            .addBox(-2.0F, -2.0F, -2.0F, 4, 4, 4);
        headSpike3.setRotationPoint(4.0F, -13.0F, 4.0F);
        headSpike3.rotateAngleX = 0.7853982F;
        headSpike3.rotateAngleY = -1.396263F;
        headSpike3.rotateAngleZ = 0.7853982F;
        head.addChild(headSpike3);
        ModelRenderer headSpike4 = new ModelRenderer(this);
        headSpike4.setTextureOffset(0, 0)
            .addBox(-4.0F, -4.0F, 0.0F, 4, 4, 4);
        headSpike4.setRotationPoint(-4.0F, -16.0F, 0.0F);
        headSpike4.rotateAngleX = 0.5585054F;
        headSpike4.rotateAngleY = -0.9250245F;
        headSpike4.rotateAngleZ = 0.5235988F;
        head.addChild(headSpike4);
        ModelRenderer headSpike5 = new ModelRenderer(this);
        headSpike5.setTextureOffset(0, 0)
            .addBox(0.0F, -4.0F, 0.0F, 4, 4, 4);
        headSpike5.setRotationPoint(4.0F, -10.0F, -5.0F);
        headSpike5.rotateAngleX = 0.5235988F;
        headSpike5.rotateAngleY = -0.9599311F;
        headSpike5.rotateAngleZ = 0.1047198F;
        head.addChild(headSpike5);
        ModelRenderer headSpike6 = new ModelRenderer(this);
        headSpike6.setTextureOffset(0, 0)
            .addBox(-2.0F, -2.0F, -2.0F, 4, 4, 4);
        headSpike6.setRotationPoint(-4.0F, -13.0F, 4.0F);
        headSpike6.rotateAngleX = 0.7853982F;
        headSpike6.rotateAngleY = -1.745329F;
        headSpike6.rotateAngleZ = 0.7853982F;
        head.addChild(headSpike6);
        ModelRenderer headSpike7 = new ModelRenderer(this);
        headSpike7.setTextureOffset(0, 0)
            .addBox(-2.0F, -2.0F, -2.0F, 4, 4, 4);
        headSpike7.setRotationPoint(0.0F, -20.0F, 4.0F);
        headSpike7.rotateAngleX = 0.7853982F;
        headSpike7.rotateAngleY = 1.570796F;
        headSpike7.rotateAngleZ = 0.7853982F;
        head.addChild(headSpike7);
        body = new ModelRenderer(this);
        body.setTextureOffset(0, 40)
            .addBox(-9.0F, -2.0F, -6.0F, 18, 12, 11);
        body.setTextureOffset(0, 70)
            .addBox(-4.5F, 10.0F, -3.0F, 9, 5, 6);
        body.setRotationPoint(0.0F, -7.0F, 0.0F);
        ModelRenderer bodySpike1 = new ModelRenderer(this);
        bodySpike1.setTextureOffset(32, 69)
            .addBox(-3.0F, -3.0F, -3.0F, 6, 6, 6);
        bodySpike1.setRotationPoint(-4.0F, -4.0F, 3.0F);
        bodySpike1.rotateAngleX = 0.2808018F;
        bodySpike1.rotateAngleY = 0.8096675F;
        bodySpike1.rotateAngleZ = 0.8339369F;
        body.addChild(bodySpike1);
        ModelRenderer bodySpike2 = new ModelRenderer(this);
        bodySpike2.setTextureOffset(32, 69)
            .addBox(-3.0F, -3.0F, -3.0F, 6, 6, 6);
        bodySpike2.setRotationPoint(4.0F, -4.0F, 3.0F);
        bodySpike2.rotateAngleX = 0.2808018F;
        bodySpike2.rotateAngleY = -0.8096757F;
        bodySpike2.rotateAngleZ = -0.8339358F;
        body.addChild(bodySpike2);
        ModelRenderer bodySpike3 = new ModelRenderer(this);
        bodySpike3.setTextureOffset(0, 0)
            .addBox(-2.0F, -2.0F, -2.0F, 4, 4, 4);
        bodySpike3.setRotationPoint(6.0F, -2.0F, -5.0F);
        bodySpike3.rotateAngleX = 1.120006F;
        bodySpike3.rotateAngleY = -1.347726F;
        bodySpike3.rotateAngleZ = -0.8969422F;
        body.addChild(bodySpike3);
        ModelRenderer bodySpike4 = new ModelRenderer(this);
        bodySpike4.setTextureOffset(32, 69)
            .addBox(-3.0F, -3.0F, -3.0F, 6, 6, 6);
        bodySpike4.setRotationPoint(0.0F, -4.0F, -4.0F);
        bodySpike4.rotateAngleX = 0.7853982F;
        bodySpike4.rotateAngleY = -1.570796F;
        bodySpike4.rotateAngleZ = 0.9599311F;
        body.addChild(bodySpike4);
        ModelRenderer bodySpike5 = new ModelRenderer(this);
        bodySpike5.setTextureOffset(0, 0)
            .addBox(-2.0F, -2.0F, -2.0F, 4, 4, 4);
        bodySpike5.setRotationPoint(-6.0F, -2.0F, -5.0F);
        bodySpike5.rotateAngleX = 1.120006F;
        bodySpike5.rotateAngleY = 1.347725F;
        bodySpike5.rotateAngleZ = 0.896934F;
        body.addChild(bodySpike5);
        rightArm = new ModelRenderer(this);
        rightArm.setTextureOffset(60, 21)
            .addBox(-13.0F, -2.5F, -3.0F, 4, 30, 6);
        rightArm.setRotationPoint(0.0F, -7.0F, 0.0F);
        ModelRenderer rightArmSpike1 = new ModelRenderer(this);
        rightArmSpike1.setTextureOffset(0, 0)
            .addBox(-2.0F, -2.0F, -2.0F, 4, 4, 4);
        rightArmSpike1.setRotationPoint(-11.0F, 0, 0.0F);
        rightArmSpike1.rotateAngleX = 0.7853982F;
        rightArmSpike1.rotateAngleY = 1.134464F;
        rightArmSpike1.rotateAngleZ = 0.9599311F;
        rightArm.addChild(rightArmSpike1);
        ModelRenderer rightArmSpike2 = new ModelRenderer(this);
        rightArmSpike2.setTextureOffset(0, 0)
            .addBox(-2.0F, -2.0F, -2.0F, 4, 4, 4);
        rightArmSpike2.setRotationPoint(-12.0F, 4, 0.0F);
        rightArmSpike2.rotateAngleX = 0.7853982F;
        rightArmSpike2.rotateAngleY = 0.0F;
        rightArmSpike2.rotateAngleZ = 0.9599311F;
        rightArm.addChild(rightArmSpike2);
        leftArm = new ModelRenderer(this);
        leftArm.setTextureOffset(60, 58)
            .addBox(9.0F, -2.5F, -3.0F, 4, 30, 6);
        leftArm.setRotationPoint(0.0F, -7.0F, 0.0F);
        ModelRenderer leftArmSpike1 = new ModelRenderer(this);
        leftArmSpike1.setTextureOffset(0, 0)
            .addBox(-2.0F, -2.0F, -2.0F, 4, 4, 4);
        leftArmSpike1.setRotationPoint(11.0F, 0, 0.0F);
        leftArmSpike1.rotateAngleX = 0.7853982F;
        leftArmSpike1.rotateAngleY = -1.134464F;
        leftArmSpike1.rotateAngleZ = -0.9599311F;
        leftArm.addChild(leftArmSpike1);
        ModelRenderer leftArmSpike2 = new ModelRenderer(this);
        leftArmSpike2.setTextureOffset(0, 0)
            .addBox(-2.0F, -2.0F, -2.0F, 4, 4, 4);
        leftArmSpike2.setRotationPoint(12.0F, 4, 0.0F);
        leftArmSpike2.rotateAngleX = 0.7853982F;
        leftArmSpike2.rotateAngleY = 0.0F;
        leftArmSpike2.rotateAngleZ = -0.9599311F;
        leftArm.addChild(leftArmSpike2);
        leftLeg = new ModelRenderer(this);
        leftLeg.setTextureOffset(37, 0)
            .addBox(-3.5F, -3.0F, -3.0F, 6, 16, 5);
        leftLeg.setRotationPoint(-4.0F, 11.0F, 0.0F);
        rightLeg = new ModelRenderer(this);
        rightLeg.mirror = true;
        rightLeg.setTextureOffset(60, 0)
            .addBox(-3.5F, -3.0F, -3.0F, 6, 16, 5);
        rightLeg.setRotationPoint(5.0F, 11.0F, 0.0F);
    }

    @Override
    public void setLivingAnimations(EntityLivingBase entity, float swing, float amount, float partial) {
        attackPartial = partial;
    }

    @Override
    public void setRotationAngles(float swing, float amount, float age, float yaw, float pitch, float scale,
        Entity entity) {
        head.rotateAngleY = yaw * (float) Math.PI / 180;
        head.rotateAngleX = pitch * (float) Math.PI / 180;
        leftLeg.rotateAngleX = -1.5F * triangle(swing, 13) * amount;
        rightLeg.rotateAngleX = -leftLeg.rotateAngleX;
        int attack = ((EntityIceGiant) entity).getAttackAnimation();
        if (attack > 0) rightArm.rotateAngleX = leftArm.rotateAngleX = -2 + 1.5F * triangle(attack - attackPartial, 10);
        else {
            rightArm.rotateAngleX = (-0.2F + 1.5F * triangle(swing, 13)) * amount;
            leftArm.rotateAngleX = (-0.2F - 1.5F * triangle(swing, 13)) * amount;
        }
    }

    @Override
    public void render(Entity entity, float swing, float amount, float age, float yaw, float pitch, float scale) {
        setRotationAngles(swing, amount, age, yaw, pitch, scale, entity);
        head.render(scale);
        body.render(scale);
        rightArm.render(scale);
        leftArm.render(scale);
        leftLeg.render(scale);
        rightLeg.render(scale);
    }

    private static float triangle(float value, float period) {
        return (Math.abs(value % period - period * 0.5F) - period * 0.25F) / (period * 0.25F);
    }
}
