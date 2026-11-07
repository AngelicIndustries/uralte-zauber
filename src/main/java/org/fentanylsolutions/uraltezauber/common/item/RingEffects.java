package org.fentanylsolutions.uraltezauber.common.item;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import org.fentanylsolutions.uraltezauber.api.artefact.ArtefactAccess;
import org.fentanylsolutions.uraltezauber.api.damage.ISpellDamageSource;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.event.SpellCastEvent;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.common.compat.hand.CastingHand;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandCompat;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.effect.MindControlEffectHandler;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.effect.SoulbindingEffectHandler;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.ownership.SpellRelations;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

/** Remaining ring mechanics; all mutations are authoritative and use the normal ownership/protection APIs. */
public final class RingEffects {

    static void modifyCast(SpellCastEvent.Pre event, EntityPlayer player, BiomeGenBase biome) {
        SpellElement element = event.getDefinition()
            .getElement();
        double potency = 1, cooldown = 1, duration = 1;
        if (element == SpellElement.EARTH && isForest(biome))
            potency *= Math.pow(1.3, ArtefactAccess.getActiveCount(player, ModItems.RING_EARTH_BIOME));
        if (element == SpellElement.LIGHTNING && player.worldObj.isThundering())
            cooldown *= Math.pow(.3, ArtefactAccess.getActiveCount(player, ModItems.RING_STORM));
        if (element == SpellElement.EARTH && !player.worldObj.isDaytime()
            && player.worldObj.provider.getMoonPhase(player.worldObj.getWorldTime()) == 0)
            cooldown *= Math.pow(.3, ArtefactAccess.getActiveCount(player, ModItems.RING_FULL_MOON));
        if (SpellIds.GREATER_TELEKINESIS.equals(event.getSpellId()))
            potency *= Math.pow(2, ArtefactAccess.getActiveCount(player, ModItems.RING_BLOCKWRANGLER));
        if (isItemConjuration(
            event.getDefinition()
                .getBehaviorId()))
            duration *= Math.pow(2, ArtefactAccess.getActiveCount(player, ModItems.RING_CONJURER));
        event.combineModifiers(
            SpellModifiers.builder()
                .multiply(BuiltInSpellModifiers.POTENCY, potency)
                .multiply(BuiltInSpellModifiers.COOLDOWN, cooldown)
                .multiply(BuiltInSpellModifiers.DURATION, duration)
                .build());
    }

    static boolean isForest(BiomeGenBase biome) {
        return biome != null && BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.FOREST)
            && !BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.CONIFEROUS)
            && !BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.JUNGLE);
    }

    static boolean isItemConjuration(ResourceLocation id) {
        return SpellIds.CONJURE_SWORD.equals(id) || SpellIds.CONJURE_BOW.equals(id)
            || SpellIds.CONJURE_PICKAXE.equals(id)
            || SpellIds.CONJURE_ARMOUR.equals(id)
            || SpellIds.FLAMING_AXE.equals(id)
            || SpellIds.FROST_AXE.equals(id)
            || SpellIds.FLAMECATCHER.equals(id);
    }

    static void afterCast(SpellCastEvent.Post event) {
        if (!(event.getCaster() instanceof EntityPlayer player) || player.worldObj.isRemote
            || !(SpellIds.HEAL.equals(event.getSpellId()) || SpellIds.HEAL_ALLY.equals(event.getSpellId())
                || SpellIds.GREATER_HEAL.equals(event.getSpellId()))
            || !ArtefactAccess.isActive(player, ModItems.RING_PALADIN)) return;
        float amount = (float) (.2 * event.getProfile()
            .scale(BuiltInSpellProperties.HEALTH, BuiltInSpellModifiers.POTENCY));
        for (Object value : player.worldObj
            .getEntitiesWithinAABB(EntityLivingBase.class, player.boundingBox.expand(4, 4, 4))) {
            EntityLivingBase target = (EntityLivingBase) value;
            if (target.isEntityAlive() && target.getDistanceSqToEntity(player) <= 16
                && SpellRelations.isAllied(player, target)
                && target.getHealth() < target.getMaxHealth()) {
                org.fentanylsolutions.uraltezauber.common.spell.SpellHealing.heal(target, amount);
                UralteZauberNetwork.sendSpellEntityEffect(SpellIds.HEAL, target);
            }
        }
    }

    static void onHurt(LivingHurtEvent event) {
        EntityLivingBase target = event.entityLiving;
        if (target.worldObj.isRemote || event.ammount <= 0
            || !(event.source.getEntity() instanceof EntityPlayer player)
            || !SpellDamage.canAffect(player, target)) return;
        if (event.source instanceof ISpellDamageSource source) {
            // Neither soulbinding retaliation nor secondary ring arcs may recursively trigger rings.
            if (source.isRetaliatory()) return;
            var definition = SpellDataManager.current()
                .get(source.getSpellId());
            if (definition == null) return;
            SpellElement element = definition.getElement();
            if (element == SpellElement.NECROMANCY) {
                if (ArtefactAccess.isActive(player, ModItems.RING_SOULBINDING))
                    SoulbindingEffectHandler.bind(player, target, 400);
                if (!SpellIds.LIFE_DRAIN.equals(source.getSpellId())) {
                    int rings = ArtefactAccess.getActiveCount(player, ModItems.RING_LEECHING);
                    for (int i = 0; i < rings; i++)
                        if (player.getHealth() < player.getMaxHealth() && target.worldObj.rand.nextFloat() < .3F) {
                            float ratio = SpellDataManager.current()
                                .require(SpellIds.LIFE_DRAIN)
                                .getBaseProperties()
                                .require(BuiltInSpellProperties.HEAL_FACTOR)
                                .floatValue();
                            player.heal(event.ammount * ratio);
                            UralteZauberNetwork.sendSpellEntityEffect(SpellIds.HEAL, player);
                        }
                }
            } else if (element == SpellElement.EARTH && ArtefactAccess.isActive(player, ModItems.RING_POISON)) {
                applyPotion(target, Potion.poison, SpellDamageType.POISON);
            } else if (element == SpellElement.SORCERY) {
                for (int i = 0, n = ArtefactAccess.getActiveCount(player, ModItems.RING_EXTRACTION); i < n; i++)
                    rechargeFirst(player, 4 + target.worldObj.rand.nextInt(3), null);
            }
            return;
        }
        if (event.source.isMagicDamage() || event.source.isProjectile()
            || event.source.isExplosion()
            || event.source.getSourceOfDamage() != player) return;
        if (ModPotions.frost != null && target.isPotionActive(ModPotions.frost) && target.getHealth() < 12) {
            for (int i = 0, n = ArtefactAccess.getActiveCount(player, ModItems.RING_SHATTERING); i < n; i++)
                if (target.worldObj.rand.nextFloat() < .15F) {
                    event.ammount = Math.max(event.ammount, 12);
                    ArtefactEventHandler.burstIceShards(
                        OwnerIdentity.of(player),
                        target,
                        1,
                        SpellDataManager.current()
                            .require(SpellIds.ICE_SHARD));
                }
        }
        ItemStack held = PlayerHandCompat.getItem(player, CastingHand.MAIN_HAND);
        if (held == null || !(held.getItem() instanceof WandItem wand)) return;
        SpellElement element = wand.getElement(held);
        if (element == SpellElement.NECROMANCY && ArtefactAccess.isActive(player, ModItems.RING_NECROMANCY_MELEE))
            applyPotion(target, Potion.wither, SpellDamageType.WITHER);
        if (element == SpellElement.EARTH && ArtefactAccess.isActive(player, ModItems.RING_EARTH_MELEE))
            applyPotion(target, Potion.poison, SpellDamageType.POISON);
        if (element == SpellElement.LIGHTNING && ArtefactAccess.isActive(player, ModItems.RING_LIGHTNING_MELEE))
            chainMelee(
                player,
                target,
                3,
                SpellDataManager.current()
                    .require(SpellIds.STATIC_AURA)
                    .getBaseProperties()
                    .require(BuiltInSpellProperties.DAMAGE)
                    .floatValue());
    }

    private static void applyPotion(EntityLivingBase target, Potion potion, SpellDamageType type) {
        if (!SpellDamage.isImmune(type, target)) target.addPotionEffect(new PotionEffect(potion.id, 200, 0));
    }

    public static void chainMelee(EntityPlayer player, EntityLivingBase struck, double radius, float damage) {
        EntityLivingBase nearest = null;
        double best = radius * radius;
        for (Object value : player.worldObj
            .getEntitiesWithinAABB(EntityLivingBase.class, player.boundingBox.expand(radius, radius, radius))) {
            EntityLivingBase candidate = (EntityLivingBase) value;
            double distance = candidate.getDistanceSqToEntity(player);
            if (candidate != struck && candidate.isEntityAlive()
                && distance <= best
                && !SpellRelations.isAllied(player, candidate)
                && SpellDamage.canAffect(player, candidate)) {
                nearest = candidate;
                best = distance;
            }
        }
        if (nearest == null
            || !SpellDamage.attackDirect(SpellIds.STATIC_AURA, player, nearest, damage, SpellDamageType.SHOCK, true))
            return;
        Vec3 start = Vec3.createVectorHelper(struck.posX, struck.boundingBox.minY + struck.height / 2, struck.posZ);
        Vec3 end = Vec3.createVectorHelper(nearest.posX, nearest.boundingBox.minY + nearest.height / 2, nearest.posZ);
        Vec3 delta = start.subtract(end);
        if (delta.lengthVector() > .001) UralteZauberNetwork.sendSpellRayEffect(
            SpellIds.CHAIN_LIGHTNING,
            new SpellRayTrace(start, delta.normalize(), new MovingObjectPosition(nearest), delta.lengthVector()),
            player.dimension);
        nearest.playSound("uraltezauber:spell.static_aura.retaliate", 1, 1.5F + player.worldObj.rand.nextFloat() * .4F);
    }

    static void spreadControl(EntityLivingBase entity) {
        if (entity.worldObj.isRemote || entity.ticksExisted % 50 != 0 || !MindControlEffectHandler.isControlled(entity))
            return;
        var owner = MindControlEffectHandler.getControllerIdentity(entity);
        if (owner == null || !(owner.getEntity() instanceof EntityPlayer player)
            || !ArtefactAccess.isActive(player, ModItems.RING_MIND_CONTROL)) return;
        int duration = entity.getActivePotionEffect(ModPotions.mindControl)
            .getDuration();
        if (duration <= 0) return;
        for (Object value : entity.worldObj
            .getEntitiesWithinAABB(EntityLiving.class, entity.boundingBox.expand(3, 3, 3))) {
            EntityLiving target = (EntityLiving) value;
            if (!target.isEntityAlive() || target.getDistanceSqToEntity(entity) > 9
                || MindControlEffectHandler.isControlled(target)
                || !MindControlEffectHandler.canControl(target)
                || SpellRelations.isAllied(player, target)
                || !SpellDamage.canAffect(player, target)
                || entity.worldObj.rand.nextInt(10) != 0) continue;
            MindControlEffectHandler.setController(target, player.getUniqueID());
            target.addPotionEffect(new PotionEffect(ModPotions.mindControl.id, duration, 0));
            MindControlEffectHandler.acquireTargetOrClear(target);
            UralteZauberNetwork.sendSpellEntityEffect(SpellIds.MIND_CONTROL, target);
        }
    }

    /** One recharge, prioritising both actual hands before the hotbar. Never multiplies refunds across wands. */
    public static boolean rechargeFirst(EntityPlayer player, int amount, ResourceLocation requiredSpell) {
        if (player.worldObj.isRemote || amount <= 0) return false;
        ItemStack main = PlayerHandCompat.getItem(player, CastingHand.MAIN_HAND),
            off = PlayerHandCompat.getItem(player, CastingHand.OFF_HAND);
        for (int i = -2; i < 9; i++) {
            ItemStack stack = i == -2 ? main : i == -1 ? off : player.inventory.mainInventory[i];
            if (i >= 0 && (stack == main || stack == off) || i == -1 && off == main) continue;
            if (stack == null || !(stack.getItem() instanceof WandItem wand)) continue;
            if (requiredSpell != null && !hasSpell(stack, wand, requiredSpell)) continue;
            int mana = wand.getMana(stack), capacity = wand.getManaCapacity(stack);
            if (mana >= capacity) continue;
            wand.setMana(stack, mana + Math.min(amount, capacity - mana));
            player.inventory.markDirty();
            return true;
        }
        return false;
    }

    private static boolean hasSpell(ItemStack stack, WandItem wand, ResourceLocation spell) {
        return WandData.getSpells(stack, wand.getSpellSlotCount(stack))
            .contains(spell);
    }

    private RingEffects() {}
}
