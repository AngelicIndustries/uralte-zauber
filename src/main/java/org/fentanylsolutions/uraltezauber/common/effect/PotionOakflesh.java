package org.fentanylsolutions.uraltezauber.common.effect;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.BaseAttributeMap;
import net.minecraft.network.play.server.S1DPacketEntityEffect;
import net.minecraft.network.play.server.S1EPacketRemoveEntityEffect;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.WorldServer;

/** Official Oakflesh attributes adapted to Minecraft 1.7's attribute system. */
public final class PotionOakflesh extends PotionMagicEffect {

    private static final String SPEED_MODIFIER_ID = "98b4ba66-7c50-4a4c-9f3f-40bcb37313b5";
    private static final String HEALTH_MODIFIER_ID = "ed9d0423-60f4-4998-bd8d-dc7c33bd45b8";

    PotionOakflesh(int id, boolean causesSlowness, double healthBonus) {
        super(id, false, 0, "potion.uraltezauber.oakflesh", "textures/gui/potion_icons/oakflesh.png");
        if (causesSlowness) {
            func_111184_a(SharedMonsterAttributes.movementSpeed, SPEED_MODIFIER_ID, -0.1, 2);
        }
        func_111184_a(SharedMonsterAttributes.maxHealth, HEALTH_MODIFIER_ID, healthBonus, 1);
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
    }

    @Override
    public void applyAttributesModifiersToEntity(EntityLivingBase entity, BaseAttributeMap attributes, int amplifier) {
        super.applyAttributesModifiersToEntity(entity, attributes, amplifier);
        if (!(entity.worldObj instanceof WorldServer)) {
            return;
        }
        PotionEffect effect = entity.getActivePotionEffect(this);
        if (effect != null) {
            ((WorldServer) entity.worldObj).getEntityTracker()
                .func_151247_a(entity, new S1DPacketEntityEffect(entity.getEntityId(), effect));
        }
    }

    @Override
    public void removeAttributesModifiersFromEntity(EntityLivingBase entity, BaseAttributeMap attributes,
        int amplifier) {
        super.removeAttributesModifiersFromEntity(entity, attributes, amplifier);
        if (entity.worldObj instanceof WorldServer) {
            ((WorldServer) entity.worldObj).getEntityTracker()
                .func_151247_a(
                    entity,
                    new S1EPacketRemoveEntityEffect(entity.getEntityId(), new PotionEffect(id, 0, amplifier)));
        }
    }
}
