package org.fentanylsolutions.uraltezauber.common.effect;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.damage.ISpellDamageSource;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Retaliates against nearby direct attackers of a Static Aura bearer. */
public final class StaticAuraEffectHandler {

    public static final StaticAuraEffectHandler INSTANCE = new StaticAuraEffectHandler();

    private static final String RETALIATION_SOUND = UralteZauber.MODID + ":spell.static_aura.retaliate";

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onLivingAttack(LivingAttackEvent event) {
        if (ModPotions.staticAura == null || !event.entityLiving.isPotionActive(ModPotions.staticAura)) {
            return;
        }
        SpellDefinition definition = SpellDataManager.current()
            .require(SpellIds.STATIC_AURA);
        double damage = definition.getBaseProperties()
            .require(BuiltInSpellProperties.DAMAGE);
        retaliateWithEffects(event.entityLiving, event.source, damage);
    }

    public static void retaliateWithEffects(EntityLivingBase defender, DamageSource source, double damage) {
        if (!retaliate(defender, source, damage)) {
            return;
        }
        sendRetaliationEffects(defender, (EntityLivingBase) source.getEntity());
    }

    static boolean retaliate(EntityLivingBase defender, DamageSource source, double damage) {
        if (defender.worldObj == null || defender.worldObj.isRemote
            || source == null
            || source.isProjectile()
            || !Double.isFinite(damage)
            || damage <= 0
            || damage > Float.MAX_VALUE
            || source instanceof ISpellDamageSource spellSource && spellSource.isRetaliatory()) {
            return false;
        }
        Entity sourceEntity = source.getEntity();
        if (!(sourceEntity instanceof EntityLivingBase attacker) || attacker == defender
            || attacker.getDistanceToEntity(defender) >= 10
            || !SpellDamage.canAffect(defender, attacker)) {
            return false;
        }
        SpellDamage.attackDirect(SpellIds.STATIC_AURA, defender, attacker, (float) damage, SpellDamageType.SHOCK, true);
        return true;
    }

    private static void sendRetaliationEffects(EntityLivingBase defender, EntityLivingBase attacker) {
        Vec3 origin = Vec3.createVectorHelper(defender.posX, defender.posY + defender.height / 2, defender.posZ);
        Vec3 end = Vec3.createVectorHelper(attacker.posX, attacker.posY + attacker.height / 2, attacker.posZ);
        // Minecraft 1.7's Vec3#subtract returns argument minus receiver.
        Vec3 offset = origin.subtract(end);
        double distance = offset.lengthVector();
        if (distance > 1.0E-6) {
            UralteZauberNetwork.sendSpellRayEffect(
                SpellIds.STATIC_AURA,
                new SpellRayTrace(origin, offset.normalize(), new MovingObjectPosition(attacker, end), distance),
                defender.worldObj.provider.dimensionId);
        }
        defender.worldObj.playSoundEffect(
            attacker.posX,
            attacker.posY,
            attacker.posZ,
            RETALIATION_SOUND,
            1,
            1.5F + defender.worldObj.rand.nextFloat() * 0.4F);
    }

    private StaticAuraEffectHandler() {}
}
