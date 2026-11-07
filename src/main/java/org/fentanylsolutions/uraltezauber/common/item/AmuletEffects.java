package org.fentanylsolutions.uraltezauber.common.item;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.artefact.ArtefactAccess;
import org.fentanylsolutions.uraltezauber.api.damage.ISpellDamageSource;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.mana.ManaStorageItem;
import org.fentanylsolutions.uraltezauber.api.minion.ISummonedCreature;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.effect.StaticAuraEffectHandler;
import org.fentanylsolutions.uraltezauber.common.entity.EntityIceBarrier;
import org.fentanylsolutions.uraltezauber.common.entity.EntityRingOfFire;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.ownership.SpellRelations;
import org.fentanylsolutions.uraltezauber.common.protection.SpellMovement;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.common.transportation.RandomTeleportation;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Server-side passive amulets. Spell-triggered sessions are owned by AmuletCasting. */
public final class AmuletEffects {

    public static final AmuletEffects INSTANCE = new AmuletEffects();

    public static boolean isAnchored(EntityLivingBase target) {
        return target instanceof EntityPlayer player && ArtefactAccess.isActive(player, ModItems.AMULET_ANCHORING);
    }

    public static boolean blocksPotion(EntityLivingBase target, int potionId) {
        if (!(target instanceof EntityPlayer player)) return false;
        return ModPotions.frost != null && potionId == ModPotions.frost.id
            && ArtefactAccess.isActive(player, ModItems.AMULET_ICE_IMMUNITY)
            || potionId == Potion.wither.id && ArtefactAccess.isActive(player, ModItems.AMULET_WITHER_IMMUNITY);
    }

    @SubscribeEvent
    public void tick(TickEvent.PlayerTickEvent event) {
        EntityPlayer player = event.player;
        if (event.phase != TickEvent.Phase.START || player.worldObj.isRemote || !player.isEntityAlive()) return;
        if (ModPotions.frost != null && player.isPotionActive(ModPotions.frost)
            && blocksPotion(player, ModPotions.frost.id)) player.removePotionEffect(ModPotions.frost.id);
        if (player.isPotionActive(Potion.wither) && blocksPotion(player, Potion.wither.id))
            player.removePotionEffect(Potion.wither.id);
        if (player.ticksExisted % 300 == 0 && ArtefactAccess.isActive(player, ModItems.AMULET_ARCANE_DEFENCE)
            && rechargeArmour(player.inventory.armorInventory)) player.inventory.markDirty();
        if (player.ticksExisted % 50 == 0 && player.getHealth() < player.getMaxHealth() / 2
            && ArtefactAccess.isActive(player, ModItems.AMULET_RECOVERY)
            && consumeArmourMana(player.inventory.armorInventory, 2, player.getRNG())) {
            player.heal(1);
            player.inventory.markDirty();
        }
        if (player.ticksExisted % 40 == 0 && ModPotions.ward != null
            && ArtefactAccess.isActive(player, ModItems.AMULET_FROST_WARDING)) {
            for (Object candidate : player.worldObj
                .getEntitiesWithinAABB(EntityIceBarrier.class, player.boundingBox.expand(1.5, 1.5, 1.5))) {
                EntityIceBarrier barrier = (EntityIceBarrier) candidate;
                double yaw = Math.toRadians(barrier.rotationYaw);
                if (barrier.canBeCollidedWith() && behindBarrier(
                    player.posX - barrier.posX,
                    player.posZ - barrier.posZ,
                    -Math.sin(yaw),
                    Math.cos(yaw))) {
                    player.addPotionEffect(new PotionEffect(ModPotions.ward.id, 50, 1));
                    break;
                }
            }
        }
    }

    static boolean behindBarrier(double dx, double dz, double forwardX, double forwardZ) {
        return dx * forwardX + dz * forwardZ < 0;
    }

    static boolean rechargeArmour(ItemStack[] armour) {
        boolean changed = false;
        for (ItemStack stack : armour) {
            if (stack == null || stack.stackSize <= 0 || !(stack.getItem() instanceof ManaStorageItem storage))
                continue;
            int mana = storage.getMana(stack);
            if (mana < storage.getManaCapacity(stack)) {
                storage.setMana(stack, mana + 1);
                changed = true;
            }
        }
        return changed;
    }

    static boolean consumeArmourMana(ItemStack[] armour, int cost, java.util.Random random) {
        List<ItemStack> charged = new ArrayList<>();
        long total = 0;
        for (ItemStack stack : armour) if (stack != null && stack.stackSize > 0
            && stack.getItem() instanceof ManaStorageItem storage
            && storage.getMana(stack) > 0) {
                charged.add(stack);
                total += storage.getMana(stack);
            }
        if (cost <= 0 || total < cost) return false;
        Collections.shuffle(charged, random);
        for (int paid = 0, index = 0; paid < cost; index = (index + 1) % charged.size()) {
            ItemStack stack = charged.get(index);
            ManaStorageItem storage = (ManaStorageItem) stack.getItem();
            int mana = storage.getMana(stack);
            if (mana > 0) {
                storage.setMana(stack, mana - 1);
                paid++;
            }
        }
        return true;
    }

    @SubscribeEvent
    public void hurt(LivingHurtEvent event) {
        if (!(event.entityLiving instanceof EntityPlayer player) || player.worldObj.isRemote
            || !Float.isFinite(event.ammount)
            || event.ammount <= 0) return;
        float original = event.ammount;
        defend(event, player);
        if (UralteZauber.isDebugMode() && (event.isCanceled() || event.ammount != original)) player.addChatMessage(
            new ChatComponentText(
                String.format(
                    "[UZ] %s: %.2f -> %s",
                    event.source instanceof ISpellDamageSource spell ? "spell " + spell.getSpellDamageType()
                        .name()
                        .toLowerCase(Locale.ROOT) : event.source.damageType,
                    original,
                    event.isCanceled() ? "cancelled" : String.format("%.2f", event.ammount))));
    }

    private static void defend(LivingHurtEvent event, EntityPlayer player) {
        DamageSource source = event.source;
        SpellDamageType type = source instanceof ISpellDamageSource spell ? spell.getSpellDamageType() : null;
        if (source.isMagicDamage() && !source.isUnblockable()
            && ArtefactAccess.isActive(player, ModItems.AMULET_WARDING)) event.ammount *= .9F;
        if (source.isFireDamage() && ArtefactAccess.isActive(player, ModItems.AMULET_FIRE_PROTECTION))
            event.ammount *= .7F;
        if (type == SpellDamageType.FROST && ArtefactAccess.isActive(player, ModItems.AMULET_ICE_PROTECTION))
            event.ammount *= .7F;
        if (type == SpellDamageType.SHOCK && ArtefactAccess.isActive(player, ModItems.AMULET_CHANNELING)
            && player.getRNG()
                .nextFloat() < .3F) {
            event.setCanceled(true);
            return;
        }
        if (!source.isUnblockable()) {
            if (ArtefactAccess.isActive(player, ModItems.AMULET_FIRE_CLOAKING) && insideAlliedFireRing(player))
                event.ammount *= .25F;
            if (ArtefactAccess.isActive(player, ModItems.AMULET_LICH) && player.getRNG()
                .nextFloat() < .15F && transferToMinion(player, source, event.ammount)) {
                event.setCanceled(true);
                return;
            }
        }
        if (isMelee(source) && source.getEntity() instanceof EntityLivingBase attacker) {
            if (ArtefactAccess.isActive(player, ModItems.AMULET_POTENTIAL) && player.getRNG()
                .nextFloat() < .2F) {
                double damage = SpellDataManager.current()
                    .require(SpellIds.STATIC_AURA)
                    .getBaseProperties()
                    .require(BuiltInSpellProperties.DAMAGE);
                StaticAuraEffectHandler.retaliateWithEffects(player, source, damage);
            }
            if (ArtefactAccess.isActive(player, ModItems.AMULET_BANISHING) && player.getRNG()
                .nextFloat() < .2F && SpellMovement.canMove(OwnerIdentity.of(player), attacker)) {
                double x = attacker.posX, y = attacker.posY, z = attacker.posZ;
                if (RandomTeleportation.teleport(attacker, 8, 16, 1)) {
                    UralteZauberNetwork.sendSpellEntityEffect(SpellIds.BANISH, attacker, x, y, z);
                    attacker.playSound("uraltezauber:spell.banish", 1, 1);
                }
            }
        }
        if (player.getHealth() <= 6 && ModPotions.transience != null
            && ArtefactAccess.isActive(player, ModItems.AMULET_TRANSIENCE)
            && player.getRNG()
                .nextFloat() < .25F) {
            player.addPotionEffect(new PotionEffect(ModPotions.transience.id, 300));
            player.addPotionEffect(new PotionEffect(Potion.invisibility.id, 300));
            UralteZauberNetwork.sendSpellEntityEffect(SpellIds.TRANSIENCE, player);
        }
    }

    static boolean isMelee(DamageSource source) {
        return source != null && source.getEntity() instanceof EntityLivingBase
            && source.getSourceOfDamage() == source.getEntity()
            && !source.isMagicDamage()
            && !source.isProjectile()
            && !source.isExplosion()
            && !(source instanceof ISpellDamageSource);
    }

    private static boolean insideAlliedFireRing(EntityPlayer player) {
        for (Object candidate : player.worldObj.getEntitiesWithinAABB(EntityRingOfFire.class, player.boundingBox)) {
            EntityRingOfFire ring = (EntityRingOfFire) candidate;
            double dx = player.posX - ring.posX, dz = player.posZ - ring.posZ;
            if (!ring.isDead && dx * dx + dz * dz <= ring.getEffectRadius() * ring.getEffectRadius()
                && (player.getUniqueID()
                    .equals(ring.getSpellOwnerId())
                    || SpellRelations.isAllied(OwnerIdentity.of(player), ring.getOwnerIdentity())))
                return true;
        }
        return false;
    }

    private static boolean transferToMinion(EntityPlayer player, DamageSource source, float amount) {
        List<EntityLivingBase> minions = new ArrayList<>();
        for (Object candidate : player.worldObj
            .getEntitiesWithinAABB(EntityLivingBase.class, player.boundingBox.expand(5, 5, 5))) {
            EntityLivingBase mob = (EntityLivingBase) candidate;
            if (mob.isEntityAlive() && mob.getDistanceSqToEntity(player) <= 25
                && mob instanceof ISummonedCreature minion
                && player.getUniqueID()
                    .equals(minion.getSpellOwnerId()))
                minions.add(mob);
        }
        if (minions.isEmpty()) return false;
        // Do not negate the player's hit if another mod vetoes damage to the chosen minion.
        return minions.get(
            player.getRNG()
                .nextInt(minions.size()))
            .attackEntityFrom(source, amount);
    }

    private AmuletEffects() {}
}
