package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;

/** Bird geometry authored for the existing Redux phoenix atlas; planar feathers remain double-sided. */
public final class ModelPhoenix extends ModelBase {

    private final ModelRenderer body, neck, head, leftWing, rightWing, tail, feathers;

    public ModelPhoenix() {
        textureWidth = textureHeight = 64;
        body = box(0, 34, -3, -7, -3, 6, 15, 6, 0, 5, 0);
        neck = box(24, 44, -1, -4, -1, 2, 4, 2, 0, -7, -3);
        head = box(24, 34, -2, -4, -5, 4, 4, 6, 0, -4, 0);
        neck.addChild(head);
        head.addChild(box(32, 44, -0.5F, -2, -7, 1, 2, 3, 0, 0, 0));
        head.addChild(box(28, 50, 0, -7, -1, 0, 5, 5, 0, 0, 0));
        leftWing = box(0, 0, 0, -27, 0, 27, 34, 0, 3, -2, 0);
        rightWing = new ModelRenderer(this, 0, 0);
        rightWing.mirror = true;
        rightWing.addBox(-27, -27, 0, 27, 34, 0);
        rightWing.setRotationPoint(-3, -2, 0);
        tail = box(20, 55, -1, 0, -1, 2, 7, 2, 0, 8, 1);
        feathers = box(0, 57, -5, 0, 0, 10, 7, 0, 0, 7, 0);
        tail.addChild(feathers);
        body.addChild(tail);
        body.addChild(neck);
        body.addChild(leftWing);
        body.addChild(rightWing);
    }

    private ModelRenderer box(int u, int v, float x, float y, float z, int w, int h, int d, float px, float py,
        float pz) {
        ModelRenderer part = new ModelRenderer(this, u, v);
        part.addBox(x, y, z, w, h, d);
        part.setRotationPoint(px, py, pz);
        return part;
    }

    @Override
    public void setRotationAngles(float swing, float amount, float age, float yaw, float pitch, float scale,
        Entity entity) {
        body.rotateAngleX = 0.2F + (float) Math.sin(age * 0.1F) * 0.08F;
        neck.rotateAngleX = pitch * (float) Math.PI / 180 - body.rotateAngleX;
        neck.rotateAngleY = yaw * (float) Math.PI / 180;
        float flap = (float) Math.sin(age * Math.PI / 11) * 0.5F;
        leftWing.rotateAngleY = flap;
        rightWing.rotateAngleY = -flap;
        tail.rotateAngleX = 0.4F + (float) Math.sin(age * 0.1F - 0.5F) * 0.1F;
        feathers.rotateAngleX = 0.4F;
    }

    @Override
    public void render(Entity entity, float swing, float amount, float age, float yaw, float pitch, float scale) {
        setRotationAngles(swing, amount, age, yaw, pitch, scale, entity);
        body.render(scale);
    }
}
