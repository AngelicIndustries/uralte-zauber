package org.fentanylsolutions.uraltezauber.common.magic;

import static org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers.BLAST_RADIUS;
import static org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers.DURATION;
import static org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers.MINION_COUNT;
import static org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers.MINION_LIFETIME;
import static org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers.POTENCY;
import static org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers.RANGE;

import java.util.Map;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;
import org.fentanylsolutions.uraltezauber.config.MagicConfig;

/**
 * The novice spells moved to the new magic by {@link TunedChannel}, each as its tuning in {@link MagicConfig} sets it.
 * Each divides its stats by the spell data's own values into the modifiers its behaviour reads, and turns on its
 * caster in its own way when it backfires.
 */
final class NoviceChannels {

    private static final TunedChannel.Shown DAMAGE = new TunedChannel.Shown("damage", ChannelProfile::number),
        REACH = new TunedChannel.Shown("reach", ChannelProfile::number),
        DURATION_SHOWN = new TunedChannel.Shown("duration", ChannelProfile::number),
        STRENGTH = new TunedChannel.Shown("strength", ChannelProfile::number);

    static void register(Map<ResourceLocation, ChannelProfile> profiles) {
        profiles.put(
            SpellIds.ARC,
            new TunedChannel(
                () -> MagicConfig.arc,
                true,
                DAMAGE,
                REACH,
                (b, damage, range) -> b.multiply(POTENCY, damage / 3)
                    .multiply(RANGE, range / 8),
                (damage, range) -> range,
                (caster, t, damage, range) -> caster
                    .attackEntityFrom(DamageSource.magic, (float) (damage * t.backfireShare))));
        profiles.put(
            SpellIds.IGNITE,
            new TunedChannel(
                () -> MagicConfig.ignite,
                false,
                new TunedChannel.Shown("burn", ChannelProfile::number),
                REACH,
                (b, burn, range) -> b.multiply(DURATION, burn / 10)
                    .multiply(RANGE, range / 10),
                (burn, range) -> range,
                (caster, t, burn, range) -> caster.setFire(Math.max(1, (int) Math.round(burn * t.backfireShare)))));
        profiles.put(
            SpellIds.SMOKE_BOMB,
            new TunedChannel(
                () -> MagicConfig.smokeBomb,
                false,
                new TunedChannel.Shown("radius", ChannelProfile::number),
                new TunedChannel.Shown("blindness", ChannelProfile::number, () -> Potion.blindness, null),
                (b, radius, blind) -> b.multiply(BLAST_RADIUS, radius / 3)
                    .multiply(DURATION, blind * 20 / 120),
                (radius, blind) -> 10,
                (caster, t, radius, blind) -> effect(caster, Potion.blindness, blind, 0)));
        profiles.put(
            SpellIds.SNARE,
            new TunedChannel(
                () -> MagicConfig.snare,
                true,
                DAMAGE,
                new TunedChannel.Shown("root", ChannelProfile::number),
                (b, damage, root) -> b.multiply(POTENCY, damage / 6)
                    .multiply(DURATION, root * 20 / 100),
                (damage, root) -> 10,
                // The trap closes on its maker
                (caster, t, damage, root) -> effect(caster, Potion.moveSlowdown, root, 2)));
        profiles.put(
            SpellIds.MINE,
            new TunedChannel(
                () -> MagicConfig.mine,
                false,
                new TunedChannel.Shown("area", area -> number(0.5 + 0.73 * area)),
                new TunedChannel.Shown("tool", NoviceChannels::toolLevel, null, NoviceChannels::pickaxe),
                (b, area, tool) -> b.multiply(BLAST_RADIUS, 1 + area * GameplayConfig.blastIncreasePerLevel)
                    .multiply(
                        POTENCY,
                        1 + (tool < 0.5 ? 0 : tool + 1) * GameplayConfig.elementalWandPotencyIncreasePerTier),
                (area, tool) -> 8,
                (caster, t, area, tool) -> effect(caster, Potion.digSlowdown, 10, 0)));
        profiles.put(
            SpellIds.LEAP,
            new TunedChannel(
                () -> MagicConfig.leap,
                false,
                STRENGTH,
                null,
                (b, strength, unused) -> b.multiply(POTENCY, strength),
                (strength, unused) -> 0,
                // Flung short, and backwards
                (caster, t, strength, unused) -> push(caster, -0.3 * strength * 0.5, 0.65 * strength * 0.5)));
        profiles.put(
            SpellIds.SNOWBALL,
            new TunedChannel(
                () -> MagicConfig.snowball,
                false,
                STRENGTH,
                null,
                (b, strength, unused) -> {},
                (strength, unused) -> 0,
                (caster, t, strength, unused) -> effect(caster, Potion.moveSlowdown, 2, 0)));
        profiles.put(
            SpellIds.CONJURE_BLOCK,
            new TunedChannel(
                () -> MagicConfig.conjureBlock,
                false,
                new TunedChannel.Shown("lifetime", ChannelProfile::number),
                REACH,
                (b, lifetime, range) -> b.multiply(DURATION, lifetime * 20 / 900)
                    .multiply(RANGE, range / 10),
                (lifetime, range) -> range,
                // Formed inside its caster for a moment
                (caster, t, lifetime, range) -> caster.attackEntityFrom(DamageSource.inWall, 2)));
        profiles.put(
            SpellIds.LIGHT,
            new TunedChannel(
                () -> MagicConfig.light,
                false,
                DURATION_SHOWN,
                REACH,
                (b, seconds, range) -> b.multiply(DURATION, seconds * 20 / 600)
                    .multiply(RANGE, range / 4),
                (seconds, range) -> range,
                (caster, t, seconds, range) -> effect(caster, Potion.blindness, 3, 0)));
        profiles.put(
            SpellIds.MUFFLE,
            new TunedChannel(
                () -> MagicConfig.muffle,
                false,
                lasting(() -> ModPotions.muffle),
                null,
                (b, seconds, unused) -> b.multiply(DURATION, seconds * 20 / 600),
                (seconds, unused) -> 0,
                (caster, t, seconds, unused) -> effect(caster, Potion.confusion, 5, 0)));
        profiles.put(
            SpellIds.HEAL,
            new TunedChannel(
                () -> MagicConfig.heal,
                true,
                new TunedChannel.Shown("healing", ChannelProfile::number),
                null,
                (b, health, unused) -> b.multiply(POTENCY, health / 4),
                (health, unused) -> 0,
                (caster, t, health, unused) -> caster
                    .attackEntityFrom(DamageSource.magic, (float) (health * t.backfireShare))));
        profiles.put(
            SpellIds.WARD,
            new TunedChannel(
                () -> MagicConfig.ward,
                false,
                lasting(() -> ModPotions.ward),
                null,
                (b, seconds, unused) -> b.multiply(DURATION, seconds * 20 / 600),
                (seconds, unused) -> 0,
                // The ward cracks inwards
                (caster, t, seconds, unused) -> effect(caster, Potion.weakness, 10, 0)));
        profiles.put(
            SpellIds.EVADE,
            new TunedChannel(
                () -> MagicConfig.evade,
                false,
                STRENGTH,
                null,
                (b, strength, unused) -> b.multiply(POTENCY, strength),
                (strength, unused) -> 0,
                (caster, t, strength, unused) -> push(caster, -strength, 0.1)));
        profiles.put(
            SpellIds.MIND_TRICK,
            new TunedChannel(
                () -> MagicConfig.mindTrick,
                false,
                lasting(() -> ModPotions.mindTrick),
                REACH,
                (b, seconds, range) -> b.multiply(DURATION, seconds * 20 / 300)
                    .multiply(RANGE, range / 8),
                (seconds, range) -> range,
                (caster, t, seconds, range) -> effect(caster, Potion.confusion, seconds, 0)));
        profiles.put(
            SpellIds.SUMMON_ZOMBIE,
            new TunedChannel(
                () -> MagicConfig.summonZombie,
                false,
                new TunedChannel.Shown("lifetime", ChannelProfile::number),
                new TunedChannel.Shown("zombies", ChannelProfile::number),
                (b, lifetime, count) -> b.multiply(MINION_LIFETIME, lifetime * 20 / 600)
                    .multiply(MINION_COUNT, count),
                (lifetime, count) -> 0,
                NoviceChannels::hostileZombie));
    }

    /** A Mine's tool level, by name. */
    /** A duration that is how long a status lasts, shown by the status's own icon. */
    private static TunedChannel.Shown lasting(java.util.function.Supplier<Potion> status) {
        return new TunedChannel.Shown("duration", ChannelProfile::number, status, null);
    }

    /** The pickaxe of a tool level. */
    private static Item pickaxe(double level) {
        return switch ((int) Math.round(level)) {
            case 0 -> Items.wooden_pickaxe;
            case 1 -> Items.stone_pickaxe;
            case 2 -> Items.iron_pickaxe;
            default -> Items.diamond_pickaxe;
        };
    }

    private static String toolLevel(double level) {
        return switch ((int) Math.round(level)) {
            case 0 -> "wood";
            case 1 -> "stone";
            case 2 -> "iron";
            default -> "diamond";
        };
    }

    private static String number(double value) {
        return ChannelProfile.number(value);
    }

    private static void effect(EntityPlayerMP caster, Potion potion, double seconds, int amplifier) {
        caster.addPotionEffect(new PotionEffect(potion.id, (int) Math.round(seconds * 20), amplifier));
    }

    /** Pushes the caster along where they look, {@code forward} of it (backwards when negative), and up. */
    private static void push(EntityPlayerMP caster, double forward, double up) {
        Vec3 look = caster.getLookVec();
        double length = Math.max(1.0E-6, Math.sqrt(look.xCoord * look.xCoord + look.zCoord * look.zCoord));
        caster.motionX = look.xCoord / length * forward;
        caster.motionZ = look.zCoord / length * forward;
        caster.motionY = Math.max(caster.motionY, up);
        caster.velocityChanged = true;
    }

    /** The summoned dead rise as their own, and turn on their summoner. */
    private static void hostileZombie(EntityPlayerMP caster, MagicConfig.SpellTuning tuning, double lifetime,
        double count) {
        EntityZombie zombie = new EntityZombie(caster.worldObj);
        Vec3 look = caster.getLookVec();
        zombie.setLocationAndAngles(caster.posX + look.xCoord * 2, caster.posY, caster.posZ + look.zCoord * 2, 0, 0);
        caster.worldObj.spawnEntityInWorld(zombie);
        zombie.setAttackTarget(caster);
    }

    private NoviceChannels() {}
}
