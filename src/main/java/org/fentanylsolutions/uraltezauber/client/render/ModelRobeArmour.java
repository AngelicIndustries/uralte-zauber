package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Cached 1.7 adaptation of Redux's GPL RobeArmorModel geometry/UVs; see ASSET_SOURCES.md. */
@SideOnly(Side.CLIENT)
public final class ModelRobeArmour extends ModelBiped {

    private static ModelRobeArmour instance;
    private final ModelRenderer robe;

    private ModelRobeArmour() {
        super(0, 0, 64, 64);
        bipedHead = new ModelRenderer(this, 0, 0);
        bipedHead.addBox(-4, -9, -4, 8, 8, 8, .501F);
        bipedHead.setTextureOffset(32, 0)
            .addBox(-4, -9, -4, 8, 8, 8, 1);
        bipedBody = new ModelRenderer(this, 16, 16);
        bipedBody.addBox(-4, 0, -2, 8, 10, 4, .75F);
        robe = new ModelRenderer(this, 16, 34);
        robe.addBox(-4, 11.5F, -2, 8, 7, 4, .75F);
        // Use the standard body path for vanilla child scaling, animation and enchantment glint.
        bipedBody.addChild(robe);
        bipedRightArm = new ModelRenderer(this, 40, 16);
        bipedRightArm.addBox(-3, -2, -2, 4, 12, 4, .75F);
        bipedRightArm.setTextureOffset(0, 37)
            .addBox(-3, -2, -2, 4, 12, 4, .2501F);
        bipedRightArm.setRotationPoint(-5, 2, 0);
        bipedLeftArm = new ModelRenderer(this, 40, 16);
        bipedLeftArm.mirror = true;
        bipedLeftArm.addBox(-1, -2, -2, 4, 12, 4, .75F);
        bipedLeftArm.setTextureOffset(0, 37)
            .addBox(-1, -2, -2, 4, 12, 4, .2501F);
        bipedLeftArm.setRotationPoint(5, 2, 0);
        bipedRightLeg = new ModelRenderer(this, 0, 16);
        bipedRightLeg.addBox(-1.9F, 0, -2, 4, 12, 4, .75F);
        bipedRightLeg.setRotationPoint(-2, 12, 0);
        bootWings(bipedRightLeg, 2.025F, .925F, -4.725F);
        bipedLeftLeg = new ModelRenderer(this, 0, 16);
        bipedLeftLeg.mirror = true;
        bipedLeftLeg.addBox(-2.1F, 0, -2, 4, 12, 4, .75F);
        bipedLeftLeg.setRotationPoint(2, 12, 0);
        bootWings(bipedLeftLeg, -1.975F, 4.725F, -.975F);
    }

    private void bootWings(ModelRenderer leg, float pivotX, float outerX, float innerX) {
        ModelRenderer wings = new ModelRenderer(this, 0, 24);
        wings.addBox(outerX, -4, -2, 0, 5, 8);
        wings.addBox(innerX, -4, -2, 0, 5, 8);
        wings.setRotationPoint(pivotX, 9, 2);
        wings.rotateAngleX = .2618F;
        leg.addChild(wings);
    }

    public static ModelBiped forSlot(EntityLivingBase wearer, int slot) {
        if (instance == null) instance = new ModelRobeArmour();
        ModelWizardArmour.prepare(instance, wearer, slot);
        return instance;
    }

    @Override
    public void setRotationAngles(float swing, float amount, float age, float yaw, float pitch, float scale,
        Entity entity) {
        super.setRotationAngles(swing, amount, age, yaw, pitch, scale, entity);
        robe.rotateAngleX = -bipedBody.rotateAngleX;
        robe.rotationPointY = isSneak ? -1 : 0;
        robe.rotationPointZ = isSneak ? -1 : 0;
    }
}
