package org.fentanylsolutions.uraltezauber.common.statue;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraftforge.common.ForgeHooks;

import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.SpellEffectIds;

/** Normal fall damage for the preserved living entity, including statues of naturally flying/gliding mobs. */
final class StatueFall {

    static void land(EntityLivingBase entity, float distance) {
        if (!FrozenEntityState.isFrozen(entity) || distance <= 0) return;
        applyLandingDamage(entity, ForgeHooks.onLivingFall(entity, distance));
    }

    /** Applies the distance accepted by Forge's fall event to the original living entity. */
    static void applyLandingDamage(EntityLivingBase entity, float distance) {
        if (!FrozenEntityState.isFrozen(entity) || distance <= 0) return;
        PotionEffect jump = entity.getActivePotionEffect(Potion.jump);
        int damage = damage(distance, jump == null ? 0 : jump.getAmplifier() + 1);
        if (damage <= 0) return;
        // Unmake the shell first so its invulnerability cannot swallow LivingAttack/LivingHurt events.
        // Keep the same entity and let attackEntityFrom invoke death/loot normally; never setDead or setHealth here.
        FrozenEntityState.thaw(entity, true);
        entity.hurtResistantTime = 0; // Do not retain an invulnerability window paused at the moment of freezing.
        entity.playSound(damage > 4 ? "game.neutral.hurt.fall.big" : "game.neutral.hurt.fall.small", 1, 1);
        if (entity.attackEntityFrom(DamageSource.fall, damage) && entity.getHealth() <= 0) {
            UralteZauberNetwork.sendSpellEntityEffect(SpellEffectIds.STATUE_SHATTERED, entity);
        }
    }

    static int damage(float distance, int jumpReduction) {
        return Math.max(0, MathHelper.ceiling_float_int(distance - 3 - jumpReduction));
    }

    private StatueFall() {}
}
