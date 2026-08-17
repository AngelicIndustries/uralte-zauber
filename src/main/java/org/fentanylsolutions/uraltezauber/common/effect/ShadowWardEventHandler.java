package org.fentanylsolutions.uraltezauber.common.effect;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraftforge.event.entity.living.LivingAttackEvent;

import org.fentanylsolutions.uraltezauber.api.damage.ISpellDamageSource;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.player.PlayerSpellData;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Replaces blockable damage against a Shadow Ward caster with two magic-damage shares. */
public final class ShadowWardEventHandler {

    public static final ShadowWardEventHandler INSTANCE = new ShadowWardEventHandler();

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onLivingAttack(LivingAttackEvent event) {
        if (!isCastingShadowWard(event.entityLiving)) {
            return;
        }
        double reflectedFraction = SpellDataManager.current()
            .require(SpellIds.SHADOW_WARD)
            .getBaseProperties()
            .require(BuiltInSpellProperties.REFLECTED_FRACTION);
        redirectAttack(event, reflectedFraction);
    }

    static boolean redirectAttack(LivingAttackEvent event, double reflectedFraction) {
        EntityLivingBase defender = event.entityLiving;
        DamageSource source = event.source;
        Entity sourceEntity = source == null ? null : source.getEntity();
        if (defender.worldObj == null || defender.worldObj.isRemote
            || !(sourceEntity instanceof EntityLivingBase attacker)
            || source.isUnblockable()
            || event.ammount <= 0
            || Float.isNaN(event.ammount)
            || Float.isInfinite(event.ammount)
            || !Double.isFinite(reflectedFraction)
            || source instanceof ISpellDamageSource spellSource && spellSource.isRetaliatory()) {
            return false;
        }

        float fraction = (float) Math.max(0, Math.min(1, reflectedFraction));
        event.setCanceled(true);

        float retainedDamage = event.ammount * (1 - fraction);
        if (retainedDamage > 0) {
            // The official spell deliberately replaces the original source with
            // plain magic damage, so armour and source-specific side effects do
            // not run a second time.
            defender.attackEntityFrom(DamageSource.magic, retainedDamage);
        }
        float returnedDamage = event.ammount * fraction;
        if (returnedDamage > 0) {
            SpellDamage
                .attackDirect(SpellIds.SHADOW_WARD, defender, attacker, returnedDamage, SpellDamageType.MAGIC, true);
        }
        return true;
    }

    private static boolean isCastingShadowWard(EntityLivingBase entity) {
        if (!(entity instanceof EntityPlayer player)) {
            return false;
        }
        PlayerSpellData data = PlayerSpellData.get(player);
        return data != null && SpellIds.SHADOW_WARD.equals(data.getActiveSpell());
    }

    private ShadowWardEventHandler() {}
}
