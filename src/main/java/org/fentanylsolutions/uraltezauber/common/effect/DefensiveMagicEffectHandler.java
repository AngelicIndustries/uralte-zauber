package org.fentanylsolutions.uraltezauber.common.effect;

import java.util.Random;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.EntityInteractEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;

import org.fentanylsolutions.uraltezauber.api.spell.event.SpellCastEvent;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Shared server-authoritative interaction and casting vetoes for defensive effects. */
public final class DefensiveMagicEffectHandler {

    public static final DefensiveMagicEffectHandler INSTANCE = new DefensiveMagicEffectHandler();

    public static boolean isTransient(Entity entity) {
        return entity instanceof EntityLivingBase living && ModPotions.transience != null
            && living.isPotionActive(ModPotions.transience);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onAttack(LivingAttackEvent event) {
        if (event.source != null && (isTransient(event.entityLiving) && event.source != DamageSource.outOfWorld
            || isTransient(event.source.getEntity()))) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEvent event) {
        if (isTransient(event.entityPlayer) || PotionParalysis.active(event.entityPlayer)) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onEntityInteract(EntityInteractEvent event) {
        if (isTransient(event.entityPlayer) || PotionParalysis.active(event.entityPlayer)) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onPlayerAttack(AttackEntityEvent event) {
        if (isTransient(event.entityPlayer) || PotionParalysis.active(event.entityPlayer)) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onBreak(BlockEvent.BreakEvent event) {
        if (isTransient(event.getPlayer()) || PotionParalysis.active(event.getPlayer())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onPreCast(SpellCastEvent.Pre event) {
        if (isTransient(event.getCaster()) || PotionParalysis.active(event.getCaster()) || isJammed(event))
            event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onCastTick(SpellCastEvent.Tick event) {
        if (isTransient(event.getCaster()) || PotionParalysis.active(event.getCaster()) || isJammed(event))
            event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onBuffModifiers(SpellCastEvent.Pre event) {
        if (event.getCaster() == null || ModPotions.fontOfMana == null) return;
        PotionEffect mana = event.getCaster()
            .getActivePotionEffect(ModPotions.fontOfMana);
        if (mana != null) event.setModifiers(
            event.getModifiers()
                .combine(
                    org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers.builder()
                        .multiply(
                            org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers.COOLDOWN,
                            1D / (2 + mana.getAmplifier()))
                        .build()));
    }

    private static boolean isJammed(SpellCastEvent event) {
        if (event.getCaster() == null || ModPotions.arcaneJammer == null) return false;
        PotionEffect effect = event.getCaster()
            .getActivePotionEffect(ModPotions.arcaneJammer);
        return effect != null && blocksCasting(
            event.getWorld()
                .getTotalWorldTime(),
            effect.getAmplifier());
    }

    public static boolean blocksCasting(long worldTime, int amplifier) {
        Random random = new Random(worldTime / 15);
        random.nextInt(2);
        return random.nextInt(Math.max(2, Math.min(257, amplifier + 2))) > 0;
    }

    private DefensiveMagicEffectHandler() {}
}
