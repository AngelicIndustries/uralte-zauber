package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.common.entity.EntityDecoy;

/** Render-only, cached lookalikes. Never mutates, mounts, teleports or ticks the real caster. */
public final class RenderDecoy extends RenderLiving {

    public RenderDecoy() {
        super(new ModelBiped(), 0.5F);
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        EntityDecoy decoy = (EntityDecoy) entity;
        EntityLivingBase owner = decoy.getSummoner();
        if (owner == null || owner instanceof EntityDecoy) {
            super.doRender(entity, x, y, z, yaw, partial);
            return;
        }
        EntityLivingBase appearance = decoy.getClientAppearance();
        boolean created = appearance == null;
        if (appearance == null) {
            if (owner instanceof EntityPlayer player)
                appearance = new EntityOtherPlayerMP(owner.worldObj, player.getGameProfile());
            else {
                NBTTagCompound nbt = new NBTTagCompound();
                if (owner.writeToNBTOptional(nbt)) {
                    Entity copy = EntityList.createEntityFromNBT(nbt, owner.worldObj);
                    if (copy instanceof EntityLivingBase living) appearance = living;
                }
            }
            if (appearance == null) {
                super.doRender(entity, x, y, z, yaw, partial);
                return;
            }
            decoy.setClientAppearance(appearance);
        }
        // Copies are not in the world's entity list, so they cannot attack, drop items or run AI.
        appearance.setPosition(decoy.posX, decoy.posY + appearance.yOffset, decoy.posZ);
        appearance.prevPosX = appearance.lastTickPosX = decoy.prevPosX;
        appearance.prevPosY = appearance.lastTickPosY = decoy.prevPosY + appearance.yOffset;
        appearance.prevPosZ = appearance.lastTickPosZ = decoy.prevPosZ;
        appearance.rotationYaw = decoy.rotationYaw;
        appearance.prevRotationYaw = decoy.prevRotationYaw;
        appearance.rotationYawHead = decoy.rotationYawHead;
        appearance.prevRotationYawHead = decoy.prevRotationYawHead;
        appearance.renderYawOffset = decoy.renderYawOffset;
        appearance.prevRenderYawOffset = decoy.prevRenderYawOffset;
        appearance.rotationPitch = decoy.rotationPitch;
        appearance.prevRotationPitch = decoy.prevRotationPitch;
        appearance.limbSwing = decoy.limbSwing;
        appearance.limbSwingAmount = decoy.limbSwingAmount;
        appearance.prevLimbSwingAmount = decoy.prevLimbSwingAmount;
        appearance.swingProgress = appearance.prevSwingProgress = 0;
        appearance.hurtTime = appearance.deathTime = 0;
        if (appearance instanceof EntityPlayer player && (created || appearance.ticksExisted != decoy.ticksExisted)) {
            // A culled appearance does not tick. Rebase after a visibility gap
            // instead of simulating several seconds of travel in one cape step.
            boolean resetCape = created || appearance.ticksExisted + 1 != decoy.ticksExisted;
            DecoyCapePose.update(player, decoy.limbSwingAmount, resetCape);
        }
        appearance.prevDistanceWalkedModified = decoy.prevDistanceWalkedModified;
        appearance.distanceWalkedModified = decoy.distanceWalkedModified;
        appearance.ticksExisted = decoy.ticksExisted;
        appearance.ridingEntity = null;
        appearance.riddenByEntity = null;
        appearance.setSneaking(false);
        appearance.setInvisible(false);
        appearance.extinguish();
        for (int slot = 0; slot < 5; slot++) appearance.setCurrentItemOrArmor(slot, owner.getEquipmentInSlot(slot));
        Render renderer = renderManager.getEntityRenderObject(appearance);
        if (renderer == this) {
            super.doRender(entity, x, y, z, yaw, partial);
            return;
        }
        renderer.doRender(appearance, x, y + appearance.yOffset, z, yaw, partial);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return new ResourceLocation("textures/entity/steve.png");
    }
}
