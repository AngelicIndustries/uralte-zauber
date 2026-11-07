package org.fentanylsolutions.uraltezauber.common.spell;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;

import org.fentanylsolutions.uraltezauber.api.artefact.ArtefactAccess;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;

/** Explicit spell healing, not a global conversion of food or regeneration. */
public final class SpellHealing {

    public static void heal(EntityLivingBase target, float amount) {
        if (!Float.isFinite(amount) || amount <= 0 || !target.isEntityAlive()) return;
        float before = target.getHealth();
        target.heal(amount);
        if (target.worldObj == null || target.worldObj.isRemote
            || target.getHealth() <= before
            || target.getHealth() < target.getMaxHealth()
            || !(target instanceof EntityPlayer player)
            || !ArtefactAccess.isActive(player, ModItems.AMULET_ABSORPTION)) return;
        target
            .setAbsorptionAmount(absorptionAfter(before, target.getMaxHealth(), amount, target.getAbsorptionAmount()));
    }

    public static float absorptionAfter(float health, float maximum, float healing, float current) {
        return Math.max(current, Math.max(0, health + healing - maximum));
    }

    private SpellHealing() {}
}
