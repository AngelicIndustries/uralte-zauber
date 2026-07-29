package org.fentanylsolutions.uraltezauber.common.casting;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;

import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.player.PlayerSpellData;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

/**
 * Official-style negative outcomes for attempting to cast an undiscovered
 * spell. The registry intentionally supports partial tier coverage while
 * dependent spell entities are still being ported.
 */
public final class SpellForfeits {

    static final float TIER_CHANGE_CHANCE = 0.2F;

    private static final Map<SpellElement, Map<SpellTier, List<Forfeit>>> REGISTRY = new EnumMap<>(SpellElement.class);

    static {
        add(SpellTier.NOVICE, SpellElement.FIRE, "burn_self", player -> player.setFire(5));
        add(
            SpellTier.APPRENTICE,
            SpellElement.FIRE,
            "explode",
            player -> player.worldObj.createExplosion(null, player.posX, player.posY, player.posZ, 1.0F, false));

        add(
            SpellTier.NOVICE,
            SpellElement.ICE,
            "freeze_self",
            player -> player.addPotionEffect(new PotionEffect(ModPotions.frost.id, 200, 0)));
        add(
            SpellTier.APPRENTICE,
            SpellElement.ICE,
            "freeze_self_2",
            player -> player.addPotionEffect(new PotionEffect(ModPotions.frost.id, 300, 1)));

        add(SpellTier.NOVICE, SpellElement.LIGHTNING, "thunder", player -> {
            player.addVelocity(-player.getLookVec().xCoord, 0, -player.getLookVec().zCoord);
            player.velocityChanged = true;
        });
        add(
            SpellTier.ADVANCED,
            SpellElement.LIGHTNING,
            "lightning",
            player -> player.worldObj.addWeatherEffect(
                new net.minecraft.entity.effect.EntityLightningBolt(
                    player.worldObj,
                    player.posX,
                    player.posY,
                    player.posZ)));

        add(
            SpellTier.NOVICE,
            SpellElement.NECROMANCY,
            "nausea",
            player -> player.addPotionEffect(new PotionEffect(Potion.confusion.id, 400, 0)));
        add(
            SpellTier.ADVANCED,
            SpellElement.NECROMANCY,
            "wither_self",
            player -> player.addPotionEffect(new PotionEffect(Potion.wither.id, 400, 0)));
        add(
            SpellTier.MASTER,
            SpellElement.NECROMANCY,
            "cripple_self",
            player -> player.attackEntityFrom(DamageSource.magic, Math.max(0, player.getHealth() - 1)));

        add(SpellTier.NOVICE, SpellElement.EARTH, "squid", player -> {
            EntitySquid squid = new EntitySquid(player.worldObj);
            squid.setPosition(player.posX, player.posY + 3, player.posZ);
            player.worldObj.spawnEntityInWorld(squid);
        });
        add(
            SpellTier.APPRENTICE,
            SpellElement.EARTH,
            "poison_self",
            player -> player.addPotionEffect(new PotionEffect(Potion.poison.id, 400, 1)));

        add(SpellTier.NOVICE, SpellElement.SORCERY, "spill_inventory", SpellForfeits::spillInventory);
        add(SpellTier.APPRENTICE, SpellElement.SORCERY, "teleport_self", SpellForfeits::randomTeleport);
        add(SpellTier.ADVANCED, SpellElement.SORCERY, "levitate_self", player -> player.addVelocity(0, 1.25, 0));

        add(
            SpellTier.NOVICE,
            SpellElement.HEALING,
            "damage_self",
            player -> player.attackEntityFrom(DamageSource.magic, 4));
        add(
            SpellTier.APPRENTICE,
            SpellElement.HEALING,
            "hunger",
            player -> player.getFoodStats()
                .addExhaustion(20));
        add(
            SpellTier.ADVANCED,
            SpellElement.HEALING,
            "blind_self",
            player -> player.addPotionEffect(new PotionEffect(Potion.blindness.id, 300, 0)));
        add(
            SpellTier.MASTER,
            SpellElement.HEALING,
            "weaken_self",
            player -> player.addPotionEffect(new PotionEffect(Potion.weakness.id, 600, 2)));
    }

    public static boolean shouldForfeit(EntityPlayerMP player, SpellDefinition definition, SpellCastSource source) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(definition, "definition");
        Objects.requireNonNull(source, "source");
        if (!GameplayConfig.enableSpellDiscovery || GameplayConfig.unknownSpellForfeitChance <= 0
            || player.capabilities.isCreativeMode
            || (source != SpellCastSource.WAND && source != SpellCastSource.SCROLL)
            || PlayerSpellData.getOrCreate(player)
                .isDiscovered(definition.getId())
            || !hasForfeit(definition.getElement())) {
            return false;
        }
        return player.getRNG()
            .nextDouble() < GameplayConfig.unknownSpellForfeitChance;
    }

    public static void apply(EntityPlayerMP player, SpellDefinition definition, SpellCastSource source) {
        Objects.requireNonNull(source, "source");
        SpellTier tier = adjustTier(
            definition.getTier(),
            player.getRNG()
                .nextFloat());
        Forfeit forfeit = select(player, definition.getElement(), tier);
        if (forfeit == null) {
            return;
        }
        forfeit.effect()
            .apply(player);
        player.worldObj.playSoundAtEntity(
            player,
            "random.fizz",
            1.0F,
            0.8F + player.getRNG()
                .nextFloat() * 0.4F);
        player.addChatMessage(
            new ChatComponentTranslation(
                "message.uraltezauber.forfeit." + forfeit.translationKey(),
                new ChatComponentTranslation(
                    source == SpellCastSource.SCROLL ? "item.uraltezauber.spell_scroll.generic"
                        : "item.uraltezauber.wand.generic")));
    }

    static SpellTier adjustTier(SpellTier tier, float roll) {
        int ordinal = tier.ordinal();
        if (roll < TIER_CHANGE_CHANCE) {
            ordinal--;
        } else if (roll > 1 - TIER_CHANGE_CHANCE) {
            ordinal++;
        }
        SpellTier[] tiers = SpellTier.values();
        return tiers[Math.max(0, Math.min(tiers.length - 1, ordinal))];
    }

    private static Forfeit select(EntityPlayerMP player, SpellElement element, SpellTier requestedTier) {
        Map<SpellTier, List<Forfeit>> byTier = REGISTRY.get(element);
        if (byTier == null || byTier.isEmpty()) {
            return null;
        }
        List<Forfeit> matches = byTier.get(requestedTier);
        if (matches == null || matches.isEmpty()) {
            matches = nearestTier(byTier, requestedTier);
        }
        return matches == null || matches.isEmpty() ? null
            : matches.get(
                player.getRNG()
                    .nextInt(matches.size()));
    }

    private static List<Forfeit> nearestTier(Map<SpellTier, List<Forfeit>> byTier, SpellTier requestedTier) {
        for (int distance = 1; distance < SpellTier.values().length; distance++) {
            int lower = requestedTier.ordinal() - distance;
            if (lower >= 0) {
                List<Forfeit> matches = byTier.get(SpellTier.values()[lower]);
                if (matches != null && !matches.isEmpty()) {
                    return matches;
                }
            }
            int higher = requestedTier.ordinal() + distance;
            if (higher < SpellTier.values().length) {
                List<Forfeit> matches = byTier.get(SpellTier.values()[higher]);
                if (matches != null && !matches.isEmpty()) {
                    return matches;
                }
            }
        }
        return null;
    }

    private static boolean hasForfeit(SpellElement element) {
        Map<SpellTier, List<Forfeit>> byTier = REGISTRY.get(element);
        return byTier != null && !byTier.isEmpty();
    }

    private static void add(SpellTier tier, SpellElement element, String translationKey, ForfeitEffect effect) {
        REGISTRY.computeIfAbsent(element, ignored -> new EnumMap<>(SpellTier.class))
            .computeIfAbsent(tier, ignored -> new ArrayList<>())
            .add(new Forfeit(translationKey, effect));
    }

    private static void spillInventory(EntityPlayerMP player) {
        for (int slot = 0; slot < player.inventory.mainInventory.length; slot++) {
            ItemStack stack = player.inventory.mainInventory[slot];
            if (stack == null) {
                continue;
            }
            player.dropPlayerItemWithRandomChoice(stack, true);
            player.inventory.mainInventory[slot] = null;
        }
        player.inventory.markDirty();
        player.inventoryContainer.detectAndSendChanges();
    }

    private static void randomTeleport(EntityPlayerMP player) {
        double angle = player.getRNG()
            .nextDouble() * Math.PI
            * 2;
        double distance = 8 + player.getRNG()
            .nextDouble() * 8;
        double x = player.posX + Math.cos(angle) * distance;
        double z = player.posZ + Math.sin(angle) * distance;
        player.playerNetServerHandler.setPlayerLocation(x, player.posY, z, player.rotationYaw, player.rotationPitch);
    }

    private static final class Forfeit {

        private final String translationKey;
        private final ForfeitEffect effect;

        private Forfeit(String translationKey, ForfeitEffect effect) {
            this.translationKey = translationKey;
            this.effect = effect;
        }

        private String translationKey() {
            return translationKey;
        }

        private ForfeitEffect effect() {
            return effect;
        }
    }

    @FunctionalInterface
    private interface ForfeitEffect {

        void apply(EntityPlayerMP player);
    }

    private SpellForfeits() {}
}
