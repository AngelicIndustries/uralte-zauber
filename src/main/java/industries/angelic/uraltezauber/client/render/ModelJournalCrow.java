/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.uraltezauber.client.render;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;

import industries.angelic.uraltezauber.common.entity.EntityJournalCrow;

/** MobRewind's adult crow with its pivots and flight pose expressed in vanilla model parts. */
final class ModelJournalCrow extends ModelBase {

    final ModelRenderer root;
    final ModelRenderer body;
    final ModelRenderer leg_left;
    final ModelRenderer leg_right;
    final ModelRenderer wing_left;
    final ModelRenderer wing_right;
    final ModelRenderer tail;
    final ModelRenderer head;
    final ModelRenderer beak;

    public ModelJournalCrow() {
        textureWidth = 32;
        textureHeight = 32;

        root = new ModelRenderer(this);
        root.setRotationPoint(0.0F, 24.0F, 0.0F);

        body = new ModelRenderer(this);
        body.setRotationPoint(0.0F, -2.1F, 0.0F);
        root.addChild(body);
        body.setTextureOffset(0, 0)
            .addBox(-1.5F, -5.0F, 0.0F, 3, 5, 3, 0.0F);

        leg_left = new ModelRenderer(this);
        leg_left.setRotationPoint(0.9F, 0.0F, 0.0F);
        body.addChild(leg_left);
        leg_left.setTextureOffset(0, 17)
            .addBox(-0.5F, -2.0F, -2.0F, 1, 2, 3, 0.0F);

        leg_right = new ModelRenderer(this);
        leg_right.setRotationPoint(-0.9F, 0.0F, 0.0F);
        body.addChild(leg_right);
        leg_right.mirror = true;
        leg_right.setTextureOffset(0, 17)
            .addBox(-0.5F, -2.0F, -2.0F, 1, 2, 3, 0.0F);

        wing_left = new ModelRenderer(this);
        wing_left.setRotationPoint(1.5F, -4.9F, 1.7F);
        body.addChild(wing_left);
        wing_left.setTextureOffset(13, 13)
            .addBox(-0.5F, 0.0F, -1.7F, 1, 6, 3, 0.0F);

        wing_right = new ModelRenderer(this);
        wing_right.setRotationPoint(-1.5F, -4.9F, 1.7F);
        body.addChild(wing_right);
        wing_right.mirror = true;
        wing_right.setTextureOffset(13, 13)
            .addBox(-0.5F, 0.0F, -1.7F, 1, 6, 3, 0.0F);

        tail = new ModelRenderer(this);
        tail.setRotationPoint(0.0F, -0.1F, 3.0F);
        body.addChild(tail);
        tail.setTextureOffset(13, 0)
            .addBox(-1.5F, 0.0F, -2.0F, 3, 4, 2, -0.1F);

        head = new ModelRenderer(this);
        head.setRotationPoint(0.0F, -4.8F, 1.7F);
        body.addChild(head);
        head.setTextureOffset(0, 9)
            .addBox(-1.5F, -2.8F, -1.5F, 3, 4, 3, -0.2F);

        beak = new ModelRenderer(this);
        beak.setRotationPoint(0.0F, -1.4F, -1.9F);
        head.addChild(beak);
        beak.setTextureOffset(13, 7)
            .addBox(-0.5F, -1.0F, -1.8F, 1, 2, 3, 0.0F);

    }

    @Override
    public void render(Entity e, float limb, float amount, float age, float yaw, float pitch, float scale) {
        EntityJournalCrow bird = (EntityJournalCrow) e;
        float partial = age - bird.ticksExisted;
        float fly = bird.flight(partial);
        float attention = bird.interest(partial) * (1 - fly);
        float beat = MathHelper.cos(age * .8F) * fly;
        float breath = MathHelper.cos(age * .07F);
        // The hop is real motion. Avoid vanilla's damage-induced limb swing here.
        float hop = (1 - fly) * (float) Math.min(1, Math.abs(bird.posY - bird.prevPosY) * 8);
        body.rotationPointY = -2.1F - .8F * Math.abs(MathHelper.sin(age * .4F)) * fly;
        body.rotateAngleX = 1.0036F + .3491F * fly + .06F * attention;
        head.rotateAngleX = -.7418F - .2618F * fly + .075F * breath - .43F * attention + .04F * beat;
        head.rotateAngleY = yaw / 57.295776F + bird.refusalYaw(partial);
        float tilt = MathHelper.sin(age * .095F);
        head.rotateAngleZ = (.08F + .32F * attention) * tilt * tilt * tilt;
        leg_left.rotateAngleX = leg_right.rotateAngleX = .5672F + .96F * fly + .32F * hop;
        tail.rotateAngleX = -.1309F + .1F * MathHelper.cos(age * .07F + 1) - .2F * hop;
        wing_left.rotateAngleX = wing_right.rotateAngleX = .0436F - 1.5708F * fly;
        wing_right.rotateAngleY = 1.5708F * fly - beat;
        wing_left.rotateAngleY = -wing_right.rotateAngleY;
        wing_left.rotationPointY = wing_right.rotationPointY = -4.9F + 2 * fly;
        wing_left.rotationPointZ = wing_right.rotationPointZ = 1.7F + fly;
        root.render(scale);
    }
}
