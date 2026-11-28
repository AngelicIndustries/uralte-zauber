package industries.angelic.uraltezauber.common.effect;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingAttackEvent;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import industries.angelic.uraltezauber.api.damage.ISpellDamageSource;
import industries.angelic.uraltezauber.api.damage.SpellDamageType;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Applies Frost to nearby living entities which directly attack an Ice Shroud bearer. */
public final class IceShroudEffectHandler {

    public static final IceShroudEffectHandler INSTANCE = new IceShroudEffectHandler();

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onLivingAttack(LivingAttackEvent event) {
        if (ModPotions.iceShroud == null || !event.entityLiving.isPotionActive(ModPotions.iceShroud)) {
            return;
        }
        SpellDefinition definition = SpellDataManager.current()
            .require(SpellIds.ICE_SHROUD);
        int duration = definition.getBaseProperties()
            .require(BuiltInSpellProperties.EFFECT_DURATION);
        int strength = definition.getBaseProperties()
            .require(BuiltInSpellProperties.EFFECT_STRENGTH);
        retaliate(event.entityLiving, event.source, duration, strength);
    }

    static boolean retaliate(EntityLivingBase defender, DamageSource source, int duration, int strength) {
        if (defender.worldObj == null || defender.worldObj.isRemote
            || source == null
            || source.isProjectile()
            || duration <= 0
            || strength < 0
            || source instanceof ISpellDamageSource spellSource && spellSource.isRetaliatory()
            || SpellDamage.isImmune(SpellDamageType.FROST, defender)) {
            return false;
        }
        Entity sourceEntity = source.getEntity();
        if (!(sourceEntity instanceof EntityLivingBase attacker) || attacker == defender
            || attacker instanceof FakePlayer
            || attacker.getDistanceToEntity(defender) >= 10
            || !SpellDamage.canAffect(defender, attacker)) {
            return false;
        }
        attacker.addPotionEffect(new PotionEffect(ModPotions.frost.id, duration, strength));
        return true;
    }

    private IceShroudEffectHandler() {}
}
