package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Cached 1.7 adaptation of Redux's GPL WizardArmorModel geometry/UVs; see ASSET_SOURCES.md. */
@SideOnly(Side.CLIENT)
public final class ModelWizardArmour extends ModelBiped {

    private static ModelWizardArmour instance;
    private final ModelRenderer robe;

    private ModelWizardArmour() {
        super(0, 0, 64, 64);
        bipedHead = new ModelRenderer(this, -18, 46);
        bipedHead.addBox(-9, -5.4F, -9, 18, 0, 18);
        bipedHead.setTextureOffset(0, 0)
            .addBox(-4, -8, -4, 8, 2, 8, .51F);
        hatSegment(48, 9, -2, -13.1342F, -8.6177F, 4, 3, 4, .1F, -.6109F);
        hatSegment(56, 20, -1, -10.2253F, -14.6971F, 2, 2, 2, 0, -1.309F);
        hatSegment(36, 10, -1.5F, -10.5364F, -13.8181F, 3, 3, 3, 0, -1.1345F);
        hatSegment(44, 37, -2.5F, -12.2005F, -6.7192F, 5, 3, 5, .2F, -.3927F);
        hatSegment(40, 45, -3, -10.6334F, -5.9848F, 6, 3, 6, .3F, -.2618F);
        hatSegment(36, 54, -3.5F, -8.6451F, -5.5392F, 7, 3, 7, .4F, -.1571F);
        bipedBody = new ModelRenderer(this, 16, 16);
        bipedBody.addBox(-4, 0, -2, 8, 9, 4, .51F);
        robe = new ModelRenderer(this, 16, 29);
        robe.addBox(-4, 10, -2, 8, 11, 4, .51F);
        // Headwear is unused by the hat: render the robe through the standard body's child path so
        // vanilla's child scaling, pose animation and armour/glint passes remain intact.
        bipedBody.addChild(robe);
        bipedRightArm = new ModelRenderer(this, 40, 16);
        bipedRightArm.addBox(-3, -2, -2, 4, 13, 4, .501F);
        bipedRightArm.setRotationPoint(-5, 2, 0);
        bipedLeftArm = new ModelRenderer(this, 40, 16);
        bipedLeftArm.mirror = true;
        bipedLeftArm.addBox(-1, -2, -2, 4, 13, 4, .501F);
        bipedLeftArm.setRotationPoint(5, 2, 0);
        bipedRightLeg = new ModelRenderer(this, 0, 16);
        bipedRightLeg.addBox(-1.9F, 0, -2, 4, 12, 4, .501F);
        bipedRightLeg.setRotationPoint(-2, 12, 0);
        bipedLeftLeg = new ModelRenderer(this, 0, 16);
        bipedLeftLeg.mirror = true;
        bipedLeftLeg.addBox(-2.1F, 0, -2, 4, 12, 4, .501F);
        bipedLeftLeg.setRotationPoint(2, 12, 0);
    }

    private void hatSegment(int u, int v, float x, float y, float z, int w, int h, int d, float inflate, float angle) {
        ModelRenderer part = new ModelRenderer(this, u, v);
        part.addBox(x, y, z, w, h, d, inflate);
        part.setRotationPoint(0, -1, 1);
        part.rotateAngleX = angle;
        bipedHead.addChild(part);
    }

    public static ModelBiped forSlot(EntityLivingBase wearer, int slot) {
        if (instance == null) instance = new ModelWizardArmour();
        prepare(instance, wearer, slot);
        return instance;
    }

    /** Shared vanilla pose setup for cached armour models; reset every field which can vary per wearer. */
    static void prepare(ModelBiped model, EntityLivingBase wearer, int slot) {
        model.bipedHead.showModel = slot == 0;
        model.bipedHeadwear.showModel = false;
        model.bipedBody.showModel = slot == 1;
        model.bipedRightArm.showModel = model.bipedLeftArm.showModel = slot == 1;
        model.bipedRightLeg.showModel = model.bipedLeftLeg.showModel = slot == 3;
        model.isSneak = wearer.isSneaking();
        model.heldItemLeft = 0;
        ItemStack held = wearer.getHeldItem();
        model.heldItemRight = held == null ? 0 : 1;
        model.aimedBow = false;
        if (held != null && wearer instanceof EntityPlayer player && player.getItemInUseCount() > 0) {
            model.aimedBow = held.getItemUseAction() == EnumAction.bow;
            if (held.getItemUseAction() == EnumAction.block) model.heldItemRight = 3;
        }
    }

    @Override
    public void setRotationAngles(float swing, float amount, float age, float yaw, float pitch, float scale,
        Entity entity) {
        super.setRotationAngles(swing, amount, age, yaw, pitch, scale, entity);
        // Keep the skirt hanging from the waist rather than jutting forward with the chest when crouching.
        robe.rotateAngleX = -bipedBody.rotateAngleX;
        robe.rotationPointY = isSneak ? -1 : 0;
        robe.rotationPointZ = isSneak ? -1 : 0;
    }
}
