package org.fentanylsolutions.uraltezauber.common.item;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import org.fentanylsolutions.uraltezauber.api.artefact.ArtefactAccess;
import org.fentanylsolutions.uraltezauber.api.damage.ISpellDamageSource;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.api.spell.SpellType;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.event.SpellCastEvent;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.common.compat.hand.CastingHand;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandCompat;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.enchantment.ImbuementWeapons;
import org.fentanylsolutions.uraltezauber.common.entity.EntityIceShard;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySpellExplosion;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.common.spell.behavior.DisintegrationBehavior;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Player-scoped artefact effects, independent of individual Baubles item callbacks. */
public final class ArtefactEventHandler {

    public static final ArtefactEventHandler INSTANCE = new ArtefactEventHandler();
    private static final int CONDENSING_INTERVAL = 150;
    static final double MINION_HEALTH_CHARM = 1.25, EXPERIENCE_CHARM = 1.5;

    @SubscribeEvent
    public void onSpellPre(SpellCastEvent.Pre event) {
        if (!(event.getCaster() instanceof EntityPlayer player)) return;
        // The cast system snapshots Pre for both charged and continuous spells. Never multiply again in Tick.
        BiomeGenBase biome = player.worldObj
            .getBiomeGenForCoords(MathHelper.floor_double(player.posX), MathHelper.floor_double(player.posZ));
        event.combineModifiers(
            castingModifiers(
                event.getDefinition()
                    .getElement(),
                PlayerHandCompat.getItem(player, CastingHand.MAIN_HAND),
                PlayerHandCompat.getItem(player, CastingHand.OFF_HAND),
                biome,
                ArtefactAccess.getActiveCount(player, ModItems.RING_BATTLEMAGE),
                ArtefactAccess.getActiveCount(player, ModItems.RING_FIRE_BIOME),
                ArtefactAccess.getActiveCount(player, ModItems.RING_ICE_BIOME)));
        RingEffects.modifyCast(event, player, biome);
        event.combineModifiers(
            charmModifiers(
                event.getDefinition(),
                event.getSource(),
                ArtefactAccess.isActive(player, ModItems.CHARM_MINION_HEALTH),
                ArtefactAccess.isActive(player, ModItems.CHARM_FLIGHT),
                ArtefactAccess.isActive(player, ModItems.CHARM_EXPERIENCE_TOME)));
    }

    /**
     * Obsidian Zombie Head: summoned creatures have 25% more health. Emerald Beetle Wing: Flight and Glide are faster
     * by a configurable multiplier. Tome of the Diligent: wands gain progression 50% faster.
     */
    public static SpellModifiers charmModifiers(SpellDefinition spell, SpellCastSource source, boolean minionHealth,
        boolean flight, boolean experience) {
        var modifiers = SpellModifiers.builder();
        if (minionHealth && spell.getType() == SpellType.MINION)
            modifiers.multiply(BuiltInSpellModifiers.MINION_HEALTH, MINION_HEALTH_CHARM);
        if (flight && (SpellIds.FLIGHT.equals(spell.getId()) || SpellIds.GLIDE.equals(spell.getId())))
            modifiers.multiply(BuiltInSpellModifiers.POTENCY, GameplayConfig.emeraldBeetleWingSpeed);
        if (experience && source == SpellCastSource.WAND)
            modifiers.multiply(BuiltInSpellModifiers.PROGRESSION, EXPERIENCE_CHARM);
        return modifiers.build();
    }

    @SubscribeEvent
    public void onSpellPost(SpellCastEvent.Post event) {
        RingEffects.afterCast(event);
    }

    @SubscribeEvent
    public void onLivingUpdate(net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent event) {
        RingEffects.spreadControl(event.entityLiving);
    }

    static SpellModifiers castingModifiers(SpellElement element, ItemStack main, ItemStack off, BiomeGenBase biome,
        int battlemage, int desert, int ice) {
        double potency = 1;
        if (battlemage > 0 && off != null
            && off.getItem() instanceof WandItem
            && main != null
            && (main.getItem() instanceof ItemSword || ImbuementWeapons.isSword(main)))
            potency *= Math.pow(1.1, battlemage);
        if (element == SpellElement.FIRE && biome != null
            && BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.HOT)
            && BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.DRY)) potency *= Math.pow(1.3, desert);
        if (element == SpellElement.ICE && biome != null
            && BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.SNOWY)) potency *= Math.pow(1.3, ice);
        return potency == 1 ? SpellModifiers.empty()
            : SpellModifiers.builder()
                .multiply(BuiltInSpellModifiers.POTENCY, potency)
                .build();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onLivingHurt(LivingHurtEvent event) {
        RingEffects.onHurt(event);
        if (event.entityLiving.worldObj.isRemote || event.ammount <= 0
            || event.source instanceof ISpellDamageSource
            || event.source.isMagicDamage()
            || event.source.isProjectile()
            || event.source.isExplosion()
            || !(event.source.getEntity() instanceof EntityPlayer player)
            || event.source.getSourceOfDamage() != player) return;
        ItemStack held = PlayerHandCompat.getItem(player, CastingHand.MAIN_HAND);
        if (held == null || !(held.getItem() instanceof WandItem wand)
            || !SpellDamage.canAffect(player, event.entityLiving)) return;
        SpellElement element = wand.getElement(held);
        if (element == SpellElement.FIRE && ArtefactAccess.isActive(player, ModItems.RING_FIRE_MELEE))
            applyTouch(event.entityLiving, element);
        else if (element == SpellElement.ICE && ArtefactAccess.isActive(player, ModItems.RING_ICE_MELEE))
            applyTouch(event.entityLiving, element);
    }

    static void applyTouch(EntityLivingBase target, SpellElement element) {
        if (target.worldObj.isRemote) return;
        if (element == SpellElement.FIRE && !SpellDamage.isImmune(SpellDamageType.FIRE, target)) target.setFire(5);
        else if (element == SpellElement.ICE && ModPotions.frost != null
            && !SpellDamage.isImmune(SpellDamageType.FROST, target)) {
                // PotionFrost owns the runtime potion/overlay sync, including fresh effects on tracked mobs.
                target.addPotionEffect(new PotionEffect(ModPotions.frost.id, 200, 0));
            }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onLivingDeath(LivingDeathEvent event) {
        EntityLivingBase target = event.entityLiving;
        if (target.worldObj.isRemote || !(event.source.getEntity() instanceof EntityPlayer player)
            || !(event.source instanceof ISpellDamageSource source)
            || !SpellDamage.canAffect(player, target)) return;
        OwnerIdentity owner = OwnerIdentity.of(player);
        if (source.getSpellDamageType() == SpellDamageType.FIRE) {
            int combustion = ArtefactAccess.getActiveCount(player, ModItems.RING_COMBUSTION);
            for (int i = 0; i < combustion; i++)
                EntitySpellExplosion.explode(owner, target.worldObj, target.posX, target.posY, target.posZ, 1.5F);
            int embers = ArtefactAccess.getActiveCount(player, ModItems.RING_DISINTEGRATION);
            // Disintegration itself already produces the full effect; don't double its burst/animation.
            if (embers > 0 && !SpellIds.DISINTEGRATION.equals(source.getSpellId())) {
                ResolvedSpellProfile profile = ResolvedSpellProfile.resolve(
                    SpellDataManager.current()
                        .require(SpellIds.DISINTEGRATION),
                    SpellModifiers.empty());
                DisintegrationBehavior.disintegrate(owner, target, profile, embers);
            }
        } else if (source.getSpellDamageType() == SpellDamageType.FROST) {
            int rings = ArtefactAccess.getActiveCount(player, ModItems.RING_ARCANE_FROST);
            if (rings > 0) burstIceShards(
                owner,
                target,
                rings,
                SpellDataManager.current()
                    .require(SpellIds.ICE_SHARD));
        }
    }

    static void burstIceShards(OwnerIdentity owner, EntityLivingBase target, int rings, SpellDefinition shardSpell) {
        if (target.worldObj.isRemote) return;
        var properties = shardSpell.getBaseProperties();
        double damage = properties.require(BuiltInSpellProperties.DAMAGE);
        if (!Double.isFinite(damage) || damage < 0 || damage > Float.MAX_VALUE) return;
        int duration = properties.require(BuiltInSpellProperties.EFFECT_DURATION);
        int strength = properties.require(BuiltInSpellProperties.EFFECT_STRENGTH);
        for (int i = 0; i < 8 * Math.min(2, rings); i++) {
            double dx = target.worldObj.rand.nextDouble() - .5;
            double dy = target.worldObj.rand.nextDouble() - .5;
            double dz = target.worldObj.rand.nextDouble() - .5;
            Vec3 direction = Vec3.createVectorHelper(dx, dy, dz);
            if (direction.lengthVector() < 1.0E-6) direction = Vec3.createVectorHelper(0, 1, 0);
            EntityIceShard shard = new EntityIceShard(target.worldObj, owner, (float) damage, duration, strength);
            shard.launch(
                target.posX + dx + Math.signum(dx) * target.width,
                target.boundingBox.minY + target.height / 2 + dy,
                target.posZ + dz + Math.signum(dz) * target.width,
                direction,
                (float) (direction.lengthVector() * 1.5),
                0);
            target.worldObj.spawnEntityInWorld(shard);
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        EntityPlayer player = event.player;
        if (event.phase != TickEvent.Phase.START || player.worldObj.isRemote
            || !player.isEntityAlive()
            || !GameplayConfig.enableRingOfCondensing
            || player.ticksExisted % CONDENSING_INTERVAL != 0) {
            return;
        }
        // Query Baubles only on recharge ticks. Two equipped copies grant two mana, not two inventory passes.
        int rings = ArtefactAccess.getActiveCount(player, ModItems.RING_CONDENSING);
        if (rechargeHotbar(player.inventory.mainInventory, rings)) {
            // Normal container synchronization carries the changed wand NBT to the client.
            player.inventory.markDirty();
        }
    }

    static boolean rechargeHotbar(ItemStack[] inventory, int amount) {
        if (amount <= 0) {
            return false;
        }
        boolean changed = false;
        for (int slot = 0; slot < Math.min(9, inventory.length); slot++) {
            ItemStack stack = inventory[slot];
            if (stack == null || stack.stackSize <= 0 || !(stack.getItem() instanceof WandItem wand)) {
                continue;
            }
            int mana = wand.getMana(stack);
            int capacity = wand.getManaCapacity(stack);
            if (mana < capacity) {
                wand.setMana(stack, mana + Math.min(amount, capacity - mana));
                changed = true;
            }
        }
        return changed;
    }

    private ArtefactEventHandler() {}
}
