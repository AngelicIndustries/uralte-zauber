package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

import org.fentanylsolutions.uraltezauber.api.spell.casting.ContinuousSpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.ContinuousSpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.common.entity.EntityShield;
import org.fentanylsolutions.uraltezauber.common.player.PlayerSpellData;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;

/** Exact player-only continuous Shield implementation from Wizardry 1.12. */
public final class ShieldBehavior implements ContinuousSpellBehavior {

    private static final int RESISTANCE_REFRESH_TICKS = 10;

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return origin.getCaster() instanceof EntityPlayer && source != SpellCastSource.NPC
            && source != SpellCastSource.DISPENSER;
    }

    @Override
    public boolean castTick(ContinuousSpellCastContext context) {
        if (!(context.getCaster() instanceof EntityPlayer player) || !player.isEntityAlive()) {
            return false;
        }
        int strength = context.getProfile()
            .getDefinition()
            .getBaseProperties()
            .require(BuiltInSpellProperties.EFFECT_STRENGTH);
        return maintainShield(player, strength, 0);
    }

    public static boolean maintainShield(EntityPlayer player, int strength, int automaticTicks) {
        PlayerSpellData data = PlayerSpellData.getOrCreate(player);
        EntityShield shield = activeShield(player, data);
        if (shield == null) {
            shield = new EntityShield(player.worldObj, player);
            if (!player.worldObj.spawnEntityInWorld(shield)) {
                return false;
            }
            data.setActiveShieldId(shield.getEntityId());
        }
        shield.refreshAutomatic(automaticTicks);
        player.addPotionEffect(new PotionEffect(Potion.resistance.id, RESISTANCE_REFRESH_TICKS, strength, false));
        return true;
    }

    @Override
    public void finishCasting(ContinuousSpellCastContext context) {
        if (!(context.getCaster() instanceof EntityPlayer player)) {
            return;
        }
        PlayerSpellData data = PlayerSpellData.get(player);
        EntityShield shield = data == null ? null : activeShield(player, data);
        if (shield != null && !shield.isAutomatic()) {
            shield.setDead();
        } else if (shield == null && data != null && data.getActiveShieldId() > 0) {
            data.clearActiveShieldId(data.getActiveShieldId());
        }
    }

    private static EntityShield activeShield(EntityPlayer player, PlayerSpellData data) {
        int entityId = data.getActiveShieldId();
        if (entityId <= 0) {
            return null;
        }
        Entity entity = player.worldObj.getEntityByID(entityId);
        if (entity instanceof EntityShield shield && !shield.isDead
            && player.getUniqueID()
                .equals(shield.getSpellOwnerId())) {
            return shield;
        }
        data.clearActiveShieldId(entityId);
        return null;
    }
}
