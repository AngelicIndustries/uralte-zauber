package org.fentanylsolutions.uraltezauber.common.effect;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.Vec3;
import net.minecraftforge.event.entity.PlaySoundAtEntityEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingSetAttackTargetEvent;

import org.fentanylsolutions.uraltezauber.api.spell.event.SpellCastEvent;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Non-visual potion mechanics. The potion classes separately synchronize their lifecycle. */
public final class UtilityMagicEffectHandler {

    public static final UtilityMagicEffectHandler INSTANCE = new UtilityMagicEffectHandler();

    @SubscribeEvent
    public void onJoin(net.minecraftforge.event.entity.EntityJoinWorldEvent event) {
        if (event.entity instanceof EntityLivingBase living) for (Object object : living.getActivePotionEffects()) {
            PotionEffect effect = (PotionEffect) object;
            if (PotionPermanentCurse.isCurse(Potion.potionTypes[effect.getPotionID()]))
                effect.setCurativeItems(java.util.Collections.emptyList());
        }
    }

    @SubscribeEvent
    public void onSound(PlaySoundAtEntityEvent event) {
        if (event.entity instanceof EntityLivingBase living && active(living, ModPotions.muffle) != null)
            event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onHurt(LivingHurtEvent event) {
        if (event.source == null || !event.source.isMagicDamage() || event.ammount <= 0) return;
        PotionEffect ward = active(event.entityLiving, ModPotions.ward);
        if (ward != null) event.ammount *= wardMultiplier(ward.getAmplifier());
        PotionEffect mark = active(event.entityLiving, ModPotions.markOfSacrifice);
        if (mark != null && event.ammount > 0) {
            event.ammount *= 1 + 0.6F * (mark.getAmplifier() + 1);
            event.entityLiving.removePotionEffect(mark.getPotionID());
        }
    }

    public static float wardMultiplier(int amplifier) {
        return Math.max(0, 1 - 0.2F * (amplifier + 1));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onParalysisHurt(LivingHurtEvent event) {
        if (event.ammount <= 0 || !PotionParalysis.active(event.entityLiving)) return;
        var definition = SpellDataManager.current()
            .get(SpellIds.PARALYSIS);
        double critical = definition == null ? 4
            : definition.getBaseProperties()
                .require(BuiltInSpellProperties.CRITICAL_HEALTH);
        if (event.entityLiving.getHealth() - event.ammount <= critical)
            event.entityLiving.removePotionEffect(ModPotions.paralysis.id);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onCast(SpellCastEvent.Pre event) {
        PotionEffect effect = active(event.getCaster(), ModPotions.empowerment);
        if (effect == null || SpellIds.EMPOWERING_PRESENCE.equals(event.getSpellId())) return;
        // Read the live data definition, not a hardcoded 15%, so JSON reloads affect the buff too.
        var definition = SpellDataManager.current()
            .require(SpellIds.EMPOWERING_PRESENCE);
        if (definition == null) return;
        double bonus = definition.getBaseProperties()
            .require(BuiltInSpellProperties.POTENCY_PER_LEVEL);
        event.combineModifiers(
            SpellModifiers.builder()
                .multiply(BuiltInSpellModifiers.POTENCY, 1 + bonus * (effect.getAmplifier() + 1))
                .build());
    }

    @SubscribeEvent
    public void onTarget(LivingSetAttackTargetEvent event) {
        if (event.entityLiving instanceof EntityLiving mob && hiddenFrom(mob, event.target)) mob.setAttackTarget(null);
    }

    @SubscribeEvent
    public void onUpdate(LivingEvent.LivingUpdateEvent event) {
        // Also clear an existing target when a spell is freshly applied, not just future acquisitions.
        if (!event.entityLiving.worldObj.isRemote && event.entityLiving.ticksExisted % 5 == 0
            && event.entityLiving instanceof EntityLiving mob
            && hiddenFrom(mob, mob.getAttackTarget())) {
            mob.setAttackTarget(null);
            mob.getNavigator()
                .clearPathEntity();
        }
    }

    static boolean hiddenFrom(EntityLiving mob, EntityLivingBase target) {
        if (target == null) return false;
        if (active(target, ModPotions.mirage) != null) return true;
        if (mob.isPotionActive(Potion.blindness) && mob.getDistanceSqToEntity(target) > 3.5 * 3.5) return true;
        if (active(target, ModPotions.muffle) == null) return false;
        Vec3 offset = Vec3
            .createVectorHelper(
                target.posX - mob.posX,
                target.boundingBox.minY + target.getEyeHeight() - mob.boundingBox.minY - mob.getEyeHeight(),
                target.posZ - mob.posZ)
            .normalize();
        return mob.getLookVec()
            .dotProduct(offset) < Math.cos(Math.PI * 0.4);
    }

    static PotionEffect active(EntityLivingBase entity, Potion potion) {
        return entity == null || potion == null ? null : entity.getActivePotionEffect(potion);
    }

    private UtilityMagicEffectHandler() {}
}
