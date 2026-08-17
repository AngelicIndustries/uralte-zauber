package org.fentanylsolutions.uraltezauber.common.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraftforge.event.entity.EntityStruckByLightningEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Replaces a spell bolt's raw lightning damage while preserving vanilla side effects. */
public final class SpellLightningEventHandler {

    public static final SpellLightningEventHandler INSTANCE = new SpellLightningEventHandler();

    static final String SUPPRESS_VANILLA_DAMAGE_TAG = "uraltezauberSuppressLightningDamage";

    private SpellLightningEventHandler() {}

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onEntityStruck(EntityStruckByLightningEvent event) {
        if (!(event.lightning instanceof EntitySpellLightningBolt lightning)) {
            return;
        }

        SpellDamage.attackIndirectWithoutKnockback(
            SpellIds.LIGHTNING_BOLT,
            lightning,
            lightning.getOwnerIdentity(),
            event.entity,
            lightning.getSpellDamage(),
            SpellDamageType.SHOCK);
        if (event.entity instanceof EntityLivingBase living && !living.isImmuneToFire()) {
            living.getEntityData()
                .setBoolean(SUPPRESS_VANILLA_DAMAGE_TAG, true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onLivingAttack(LivingAttackEvent event) {
        NBTTagCompound data = event.entityLiving.getEntityData();
        if (event.source != DamageSource.inFire || !data.hasKey(SUPPRESS_VANILLA_DAMAGE_TAG)) {
            return;
        }
        event.setCanceled(true);
        data.removeTag(SUPPRESS_VANILLA_DAMAGE_TAG);
    }
}
