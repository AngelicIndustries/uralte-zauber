package org.fentanylsolutions.uraltezauber.common.effect;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.DamageSource;
import net.minecraftforge.event.entity.living.LivingAttackEvent;

import org.fentanylsolutions.uraltezauber.api.damage.ISpellDamageSource;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Ignites nearby living attackers which strike a Fireskin-protected entity directly. */
public final class FireskinEffectHandler {

    public static final FireskinEffectHandler INSTANCE = new FireskinEffectHandler();

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onLivingAttack(LivingAttackEvent event) {
        if (ModPotions.fireskin == null || !event.entityLiving.isPotionActive(ModPotions.fireskin)) {
            return;
        }
        int burnDuration = SpellDataManager.current()
            .require(SpellIds.FIRESKIN)
            .getBaseProperties()
            .require(BuiltInSpellProperties.BURN_DURATION);
        retaliate(event.entityLiving, event.source, burnDuration);
    }

    static boolean retaliate(EntityLivingBase defender, DamageSource source, int burnDurationSeconds) {
        if (defender.worldObj == null || defender.worldObj.isRemote
            || source == null
            || source.isProjectile()
            || burnDurationSeconds <= 0
            || burnDurationSeconds > Integer.MAX_VALUE / 20
            || source instanceof ISpellDamageSource spellSource && spellSource.isRetaliatory()
            || SpellDamage.isImmune(SpellDamageType.FIRE, defender)) {
            return false;
        }
        Entity sourceEntity = source.getEntity();
        if (!(sourceEntity instanceof EntityLivingBase attacker) || attacker == defender
            || attacker.getDistanceToEntity(defender) >= 10
            || !SpellDamage.canAffect(defender, attacker)) {
            return false;
        }
        attacker.setFire(burnDurationSeconds);
        return true;
    }

    private FireskinEffectHandler() {}
}
