package org.fentanylsolutions.uraltezauber.common.magic;

import static org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers.BLAST_RADIUS;
import static org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers.DURATION;
import static org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers.KNOCKBACK;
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

    private static final TunedChannel.Shown DAMAGE = new TunedChannel.Shown("damage"),
        REACH = new TunedChannel.Shown("reach"), DURATION_SHOWN = new TunedChannel.Shown("duration"),
        STRENGTH = new TunedChannel.Shown("strength");

    static void register(Map<ResourceLocation, ChannelProfile> profiles) {
        profiles.put(
            SpellIds.MAGIC_MISSILE,
            new TunedChannel(
                () -> MagicConfig.magicMissile,
                DAMAGE,
                REACH,
                (b, damage, range) -> b.multiply(POTENCY, damage / 3)
                    .multiply(RANGE, range / 18),
                (damage, range) -> range,
                (caster, t, damage, range) -> caster
                    .attackEntityFrom(DamageSource.magic, (float) (damage * t.backfireShare))));
        profiles.put(
            SpellIds.THUNDERBOLT,
            new TunedChannel(
                () -> MagicConfig.thunderbolt,
                DAMAGE,
                new TunedChannel.Shown("knockback"),
                (b, damage, knockback) -> b.multiply(POTENCY, damage / 3)
                    .multiply(KNOCKBACK, knockback / 0.2),
                (damage, knockback) -> 12,
                // The bolt shocks its caster
                (caster, t, damage, knockback) -> caster
                    .attackEntityFrom(DamageSource.magic, (float) (damage * t.backfireShare))));
        profiles.put(
            SpellIds.FREEZE,
            new TunedChannel(
                () -> MagicConfig.freeze,
                DAMAGE,
                DURATION_SHOWN,
                (b, damage, seconds) -> b.multiply(POTENCY, damage / 3)
                    .multiply(DURATION, seconds * 20 / 200),
                (damage, seconds) -> 10,
                (caster, t, damage, seconds) -> effect(caster, ModPotions.frost, seconds, 0)));
        profiles.put(
            SpellIds.DART,
            new TunedChannel(
                () -> MagicConfig.dart,
                DAMAGE,
                DURATION_SHOWN,
                (b, damage, seconds) -> b.multiply(POTENCY, damage / 4)
                    .multiply(DURATION, seconds * 20 / 200),
                (damage, seconds) -> 15,
                (caster, t, damage, seconds) -> effect(caster, Potion.weakness, seconds, 0)));
        profiles.put(
            SpellIds.ARC,
            new TunedChannel(
                () -> MagicConfig.arc,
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
                new TunedChannel.Shown("burn"),
                REACH,
                (b, burn, range) -> b.multiply(DURATION, burn / 10)
                    .multiply(RANGE, range / 10),
                (burn, range) -> range,
                (caster, t, burn, range) -> caster.setFire(Math.max(1, (int) Math.round(burn * t.backfireShare)))));
        profiles.put(
            SpellIds.SMOKE_BOMB,
            new TunedChannel(
                () -> MagicConfig.smokeBomb,
                new TunedChannel.Shown("radius"),
                new TunedChannel.Shown("blindness"),
                (b, radius, blind) -> b.multiply(BLAST_RADIUS, radius / 3)
                    .multiply(DURATION, blind * 20 / 120),
                (radius, blind) -> 10,
                (caster, t, radius, blind) -> effect(caster, Potion.blindness, blind, 0)));
        profiles.put(
            SpellIds.SNARE,
            new TunedChannel(
                () -> MagicConfig.snare,
                DAMAGE,
                new TunedChannel.Shown("root"),
                (b, damage, root) -> b.multiply(POTENCY, damage / 6)
                    .multiply(DURATION, root * 20 / 100),
                (damage, root) -> 10,
                // The trap closes on its maker
                (caster, t, damage, root) -> effect(caster, Potion.moveSlowdown, root, 2)));
        profiles.put(
            SpellIds.MINE,
            new TunedChannel(
                () -> MagicConfig.mine,
                new TunedChannel.Shown("area").format(area -> number(0.5 + 0.73 * area)),
                new TunedChannel.Shown("tool").format(NoviceChannels::toolLevel)
                    .item(NoviceChannels::pickaxe)
                    .whole(),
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
                STRENGTH,
                null,
                (b, strength, unused) -> {},
                (strength, unused) -> 0,
                (caster, t, strength, unused) -> effect(caster, Potion.moveSlowdown, 2, 0)));
        profiles.put(
            SpellIds.CONJURE_BLOCK,
            new TunedChannel(
                () -> MagicConfig.conjureBlock,
                new TunedChannel.Shown("lifetime"),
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
                DURATION_SHOWN,
                null,
                (b, seconds, unused) -> b.multiply(DURATION, seconds * 20 / 600),
                (seconds, unused) -> 0,
                (caster, t, seconds, unused) -> effect(caster, Potion.confusion, 5, 0)));
        profiles.put(
            SpellIds.HEAL,
            new TunedChannel(
                () -> MagicConfig.heal,
                new TunedChannel.Shown("healing"),
                null,
                (b, health, unused) -> b.multiply(POTENCY, health / 4),
                (health, unused) -> 0,
                (caster, t, health, unused) -> caster
                    .attackEntityFrom(DamageSource.magic, (float) (health * t.backfireShare))));
        profiles.put(
            SpellIds.WARD,
            new TunedChannel(
                () -> MagicConfig.ward,
                // How long by the hourglass; how strong by the Ward's own symbol
                DURATION_SHOWN,
                new TunedChannel.Shown("level").format(NoviceChannels::roman)
                    .status(() -> ModPotions.ward)
                    .whole(),
                (b, seconds, level) -> b.multiply(DURATION, seconds * 20 / 600)
                    .multiply(POTENCY, levelPotency(level)),
                (seconds, level) -> 0,
                // The ward cracks inwards
                (caster, t, seconds, unused) -> effect(caster, Potion.weakness, 10, 0)));
        profiles.put(
            SpellIds.EVADE,
            new TunedChannel(
                () -> MagicConfig.evade,
                STRENGTH,
                null,
                (b, strength, unused) -> b.multiply(POTENCY, strength),
                (strength, unused) -> 0,
                (caster, t, strength, unused) -> push(caster, -strength, 0.1)));
        profiles.put(
            SpellIds.MIND_TRICK,
            new TunedChannel(
                () -> MagicConfig.mindTrick,
                DURATION_SHOWN,
                REACH,
                (b, seconds, range) -> b.multiply(DURATION, seconds * 20 / 300)
                    .multiply(RANGE, range / 8),
                (seconds, range) -> range,
                (caster, t, seconds, range) -> effect(caster, Potion.confusion, seconds, 0)));
        profiles.put(
            SpellIds.SUMMON_ZOMBIE,
            new TunedChannel(
                () -> MagicConfig.summonZombie,
                new TunedChannel.Shown("lifetime"),
                new TunedChannel.Shown("zombies").whole(),
                (b, lifetime, count) -> b.multiply(MINION_LIFETIME, lifetime * 20 / 600)
                    .multiply(MINION_COUNT, count),
                (lifetime, count) -> 0,
                NoviceChannels::hostileZombie));
    }

    /** A Mine's tool level, by name. */
    /** The potency that raises a status cast at level I to this level, by the standard potency bonus. */
    private static double levelPotency(double level) {
        return 1 + 0.4 * Math.max(0, level - 1) + 1.0E-6;
    }

    /** A level as a status names it: I, II, III. */
    private static String roman(double level) {
        String[] numerals = { "I", "II", "III", "IV", "V", "VI" };
        int index = (int) Math.round(level) - 1;
        return index >= 0 && index < numerals.length ? numerals[index] : number(level);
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
