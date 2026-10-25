package org.fentanylsolutions.uraltezauber.common.effect;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.Constants.NBT;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.damage.ISpellDamageSource;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.player.PlayerSpellData;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Maintains permanent caster-target links and mirrors blockable damage. */
public final class SoulbindingEffectHandler {

    public static final SoulbindingEffectHandler INSTANCE = new SoulbindingEffectHandler();

    static final String CASTER_DATA_KEY = UralteZauber.MODID + ":soulbindingCasters";
    private static final String UUID_MOST_KEY = "most";
    private static final String UUID_LEAST_KEY = "least";
    private static final int CASTER_LIMIT = 1024;
    private static final String RETALIATION_SOUND = UralteZauber.MODID + ":spell.curse_of_soulbinding.retaliate";

    public static boolean bind(EntityPlayer caster, EntityLivingBase target) {
        return bind(caster, target, Integer.MAX_VALUE);
    }

    /** Timed artefact links use the same cleanup/ownership path as the permanent curse. */
    public static boolean bind(EntityPlayer caster, EntityLivingBase target, int duration) {
        if (caster == null || target == null
            || target.worldObj == null
            || target.worldObj.isRemote
            || caster.worldObj != target.worldObj
            || ModPotions.soulbinding == null
            || duration <= 0) {
            return false;
        }
        PlayerSpellData data = PlayerSpellData.getOrCreate(caster);
        UUID targetId = target.getUniqueID();
        if (!data.getSoulboundTargets()
            .contains(targetId) && !data.addSoulboundTarget(targetId)) {
            return false;
        }

        UUID casterId = caster.getUniqueID();
        if (!addCaster(target, casterId)) {
            data.removeSoulboundTarget(targetId);
            return false;
        }

        PotionEffect effect = new PotionEffect(ModPotions.soulbinding.id, duration, 0);
        makeUncurable(effect);
        // Wizardry curses are only curable by the dedicated purification item,
        // which has not been ported yet; milk and Cure Effects must not lift it.
        target.addPotionEffect(effect);
        if (!target.isPotionActive(ModPotions.soulbinding)) {
            removeCaster(target, casterId);
            data.removeSoulboundTarget(targetId);
            return false;
        }
        return true;
    }

    /** Restores an inbound curse when Forge replaces a player during dimension travel. */
    public static void copyDimensionTargetState(EntityPlayer original, EntityPlayer clone) {
        if (original == null || clone == null
            || clone.worldObj == null
            || clone.worldObj.isRemote
            || ModPotions.soulbinding == null
            || !original.isPotionActive(ModPotions.soulbinding)) {
            return;
        }
        Set<UUID> casters = getCasters(original);
        if (casters.isEmpty()) {
            return;
        }
        writeCasters(clone, casters);
        clone.addPotionEffect(new PotionEffect(original.getActivePotionEffect(ModPotions.soulbinding)));
    }

    @SubscribeEvent
    public void onLivingHurt(LivingHurtEvent event) {
        if (event.entityLiving instanceof EntityPlayer player) {
            mirrorDamage(player, event.source, event.ammount);
        }
    }

    @SubscribeEvent
    public void onEntityJoinWorld(EntityJoinWorldEvent event) {
        if (event.world.isRemote || ModPotions.soulbinding == null
            || !(event.entity instanceof EntityLivingBase living)) {
            return;
        }
        PotionEffect effect = living.getActivePotionEffect(ModPotions.soulbinding);
        if (effect != null) {
            makeUncurable(effect);
        }
    }

    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        EntityLivingBase dead = event.entityLiving;
        if (dead.worldObj == null || dead.worldObj.isRemote) {
            return;
        }
        if (dead instanceof EntityPlayer player) {
            clearCasterBindings(player);
        }
        unlinkTarget(dead);
    }

    static int mirrorDamage(EntityPlayer caster, DamageSource originalSource, float amount) {
        if (!canMirror(caster, originalSource, amount)) {
            return 0;
        }
        PlayerSpellData data = PlayerSpellData.get(caster);
        if (data == null || data.getSoulboundTargets()
            .isEmpty()) {
            return 0;
        }

        int damagedTargets = 0;
        UUID casterId = caster.getUniqueID();
        for (UUID targetId : new ArrayList<>(data.getSoulboundTargets())) {
            Entity entity = findLoadedEntity(caster.worldObj, targetId);
            if (!(entity instanceof EntityLivingBase target)) {
                // An unloaded target may still be alive. Keep the persistent
                // link so changing dimension does not silently lift the curse.
                continue;
            }
            if (!target.isEntityAlive() || !target.isPotionActive(ModPotions.soulbinding)
                || !getCasters(target).contains(casterId)) {
                data.removeSoulboundTarget(targetId);
                removeCaster(target, casterId);
                continue;
            }
            if (SpellDamage
                .attackDirect(SpellIds.CURSE_OF_SOULBINDING, caster, target, amount, SpellDamageType.MAGIC, true)) {
                damagedTargets++;
                target.worldObj
                    .playSoundAtEntity(target, RETALIATION_SOUND, 1, 1 + target.worldObj.rand.nextFloat() * 0.2F);
            }
        }
        return damagedTargets;
    }

    static boolean canMirror(EntityLivingBase caster, DamageSource source, float amount) {
        return caster != null && caster.worldObj != null
            && !caster.worldObj.isRemote
            && source != null
            && !source.isUnblockable()
            && amount > 0
            && !Float.isNaN(amount)
            && !Float.isInfinite(amount)
            && (!(source instanceof ISpellDamageSource spellSource) || !spellSource.isRetaliatory());
    }

    static PotionEffect createCurseEffect() {
        PotionEffect effect = new PotionEffect(ModPotions.soulbinding.id, Integer.MAX_VALUE, 0);
        makeUncurable(effect);
        return effect;
    }

    private static void makeUncurable(PotionEffect effect) {
        effect.setCurativeItems(java.util.Collections.emptyList());
    }

    /** Called by the potion when a cure or command explicitly removes the curse. */
    static void onEffectRemoved(EntityLivingBase target) {
        if (target.worldObj != null && !target.worldObj.isRemote) {
            unlinkTarget(target);
        }
    }

    static Set<UUID> getCasters(EntityLivingBase target) {
        Set<UUID> result = new LinkedHashSet<>();
        NBTTagList list = target.getEntityData()
            .getTagList(CASTER_DATA_KEY, NBT.TAG_COMPOUND);
        int limit = Math.min(list.tagCount(), CASTER_LIMIT);
        for (int index = 0; index < limit; index++) {
            NBTTagCompound entry = list.getCompoundTagAt(index);
            UUID value = new UUID(entry.getLong(UUID_MOST_KEY), entry.getLong(UUID_LEAST_KEY));
            if (value.getMostSignificantBits() != 0 || value.getLeastSignificantBits() != 0) {
                result.add(value);
            }
        }
        return result;
    }

    static boolean addCaster(EntityLivingBase target, UUID casterId) {
        Set<UUID> casters = getCasters(target);
        if (casters.contains(casterId)) {
            return true;
        }
        if (casters.size() >= CASTER_LIMIT) {
            return false;
        }
        casters.add(casterId);
        writeCasters(target, casters);
        return true;
    }

    static void removeCaster(EntityLivingBase target, UUID casterId) {
        Set<UUID> casters = getCasters(target);
        if (casters.remove(casterId)) {
            writeCasters(target, casters);
        }
    }

    private static void clearCasterBindings(EntityPlayer caster) {
        PlayerSpellData data = PlayerSpellData.get(caster);
        if (data == null) {
            return;
        }
        UUID casterId = caster.getUniqueID();
        for (UUID targetId : new ArrayList<>(data.getSoulboundTargets())) {
            Entity entity = findLoadedEntityAcrossServer(caster.worldObj, targetId);
            if (!(entity instanceof EntityLivingBase target)) {
                continue;
            }
            removeCaster(target, casterId);
            if (getCasters(target).isEmpty() && ModPotions.soulbinding != null
                && target.isPotionActive(ModPotions.soulbinding)) {
                target.removePotionEffect(ModPotions.soulbinding.id);
            }
        }
        data.clearSoulboundTargets();
    }

    private static void unlinkTarget(EntityLivingBase target) {
        UUID targetId = target.getUniqueID();
        Set<UUID> casterIds = getCasters(target);
        target.getEntityData()
            .removeTag(CASTER_DATA_KEY);
        for (UUID casterId : casterIds) {
            EntityPlayer caster = findOnlinePlayer(target.worldObj, casterId);
            if (caster != null) {
                PlayerSpellData data = PlayerSpellData.get(caster);
                if (data != null) {
                    data.removeSoulboundTarget(targetId);
                }
            }
        }
    }

    private static void writeCasters(EntityLivingBase target, Set<UUID> casters) {
        if (casters.isEmpty()) {
            target.getEntityData()
                .removeTag(CASTER_DATA_KEY);
            return;
        }
        NBTTagList list = new NBTTagList();
        casters.stream()
            .sorted(java.util.Comparator.comparing(UUID::toString))
            .forEach(casterId -> {
                NBTTagCompound entry = new NBTTagCompound();
                entry.setLong(UUID_MOST_KEY, casterId.getMostSignificantBits());
                entry.setLong(UUID_LEAST_KEY, casterId.getLeastSignificantBits());
                list.appendTag(entry);
            });
        target.getEntityData()
            .setTag(CASTER_DATA_KEY, list);
    }

    private static Entity findLoadedEntityAcrossServer(World preferredWorld, UUID entityId) {
        Entity found = findLoadedEntity(preferredWorld, entityId);
        if (found != null) {
            return found;
        }
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null || server.worldServers == null) {
            return null;
        }
        for (WorldServer world : server.worldServers) {
            if (world != null && world != preferredWorld) {
                found = findLoadedEntity(world, entityId);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static Entity findLoadedEntity(World world, UUID entityId) {
        if (world == null) {
            return null;
        }
        for (Object candidate : world.loadedEntityList) {
            if (candidate instanceof Entity entity && entityId.equals(entity.getUniqueID())) {
                return entity;
            }
        }
        return null;
    }

    private static EntityPlayer findOnlinePlayer(World world, UUID playerId) {
        MinecraftServer server = MinecraftServer.getServer();
        if (server != null && server.getConfigurationManager() != null) {
            for (Object candidate : server.getConfigurationManager().playerEntityList) {
                if (candidate instanceof EntityPlayer player && playerId.equals(player.getUniqueID())) {
                    return player;
                }
            }
        }
        if (world != null) {
            for (Object candidate : world.playerEntities) {
                if (candidate instanceof EntityPlayer player && playerId.equals(player.getUniqueID())) {
                    return player;
                }
            }
        }
        return null;
    }

    private SoulbindingEffectHandler() {}
}
