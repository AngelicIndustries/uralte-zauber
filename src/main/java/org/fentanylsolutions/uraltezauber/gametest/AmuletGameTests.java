package org.fentanylsolutions.uraltezauber.gametest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerDropsEvent;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastResult;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.common.block.ModBlocks;
import org.fentanylsolutions.uraltezauber.common.casting.SpellCasting;
import org.fentanylsolutions.uraltezauber.common.casting.SpellForfeits;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.entity.EntityIceBarrier;
import org.fentanylsolutions.uraltezauber.common.entity.EntityRingOfFire;
import org.fentanylsolutions.uraltezauber.common.entity.EntityShield;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySpiderMinion;
import org.fentanylsolutions.uraltezauber.common.item.AmuletResurrection;
import org.fentanylsolutions.uraltezauber.common.item.ItemWizardArmour;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.player.PlayerSpellData;
import org.fentanylsolutions.uraltezauber.common.spell.RingOfFireStats;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.common.tile.TileEntityExpiringSpellBlock;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * In-world tests of the amulets, run with {@code /uztest amulet}. Each compares a player wearing the amulet with one
 * who isn't, so a test also fails if the effect happens without the amulet.
 */
public final class AmuletGameTests {

    private AmuletGameTests() {}

    @GameTest(timeout = 700, description = "Arcane Defense restores 1 mana per worn piece every 15 seconds")
    public static void arcaneDefenseRechargesWornArmour(TestContext t) {
        TestPlayer wearer = t.player("Wearer", 0, 0);
        TestPlayer control = t.player("Control", 3, 0);
        ItemWizardArmour hat = ModItems.WIZARD_HAT;
        int capacity = hat.getManaCapacity(new ItemStack(hat));
        for (TestPlayer player : new TestPlayer[] { wearer, control }) {
            player.wear(3, drained(hat, 10))
                .wear(0, new ItemStack(ModItems.WIZARD_BOOTS));
        }
        wearer.equip(ModItems.AMULET_ARCANE_DEFENCE);
        t.sequence()
            .waitUntil("the drained hat gains mana", () -> mana(wearer, 3) == capacity - 9, 310)
            .then(() -> {
                t.check(mana(wearer, 0) == fullMana(wearer, 0), "full boots should stay full");
                t.check(mana(control, 3) == capacity - 10, "the control's hat should not recharge");
            })
            .waitUntil("a second recharge", () -> mana(wearer, 3) == capacity - 8, 310)
            .succeed();
    }

    @GameTest(description = "Warding cuts blockable magic damage by 10%")
    public static void wardingReducesMagicDamage(TestContext t) {
        TestPlayer wearer = t.player("Wearer", 0, 0);
        TestPlayer control = t.player("Control", 3, 0);
        wearer.equip(ModItems.AMULET_WARDING);
        t.sequence()
            .then(() -> {
                t.checkNear(3.6, wearer.hurt(SpellDamageType.MAGIC, 4), "magic spell damage with Warding");
                t.checkNear(4, control.hurt(SpellDamageType.MAGIC, 4), "magic spell damage without Warding");
                t.checkNear(4, wearer.hurt(DamageSource.anvil, 4), "blockable non-magic damage with Warding");
            })
            .succeed();
    }

    @GameTest(description = "Wisdom halves the undiscovered-spell mishap chance")
    public static void wisdomHalvesMishapChance(TestContext t) {
        TestPlayer wearer = t.player("Wearer", 0, 0);
        TestPlayer control = t.player("Control", 3, 0);
        wearer.equip(ModItems.AMULET_WISDOM);
        double chance = GameplayConfig.unknownSpellForfeitChance;
        GameplayConfig.unknownSpellForfeitChance = 1;
        t.cleanup(() -> GameplayConfig.unknownSpellForfeitChance = chance);
        SpellDefinition heal = SpellDataManager.current()
            .require(SpellIds.HEAL);
        t.sequence()
            .then(() -> {
                int rolls = 1000;
                int withWisdom = 0, without = 0;
                for (int i = 0; i < rolls; i++) {
                    if (SpellForfeits.shouldForfeit(wearer.entity(), heal, SpellCastSource.WAND)) withWisdom++;
                    if (SpellForfeits.shouldForfeit(control.entity(), heal, SpellCastSource.WAND)) without++;
                }
                t.check(without == rolls, "at chance 1.0 every roll should mishap without Wisdom, got " + without);
                t.checkBetween(420, 580, withWisdom, "mishaps in " + rolls + " rolls with Wisdom");
            })
            .succeed();
    }

    @GameTest(description = "Flamefast cuts vanilla and spell fire damage by 30%")
    public static void flamefastReducesFireDamage(TestContext t) {
        TestPlayer wearer = t.player("Wearer", 0, 0);
        TestPlayer control = t.player("Control", 3, 0);
        wearer.equip(ModItems.AMULET_FIRE_PROTECTION);
        t.sequence()
            .then(() -> {
                t.checkNear(2.8, wearer.hurt(SpellDamageType.FIRE, 4), "fire spell damage with Flamefast");
                t.checkNear(2.8, wearer.hurt(DamageSource.lava, 4), "lava with Flamefast");
                t.checkNear(0.7, wearer.hurt(DamageSource.inFire, 1), "standing in fire with Flamefast");
                t.checkNear(0.7, wearer.hurt(DamageSource.onFire, 1), "burning with Flamefast");
                t.checkNear(4, wearer.hurt(SpellDamageType.MAGIC, 4), "non-fire damage with Flamefast");
                t.checkNear(4, control.hurt(DamageSource.lava, 4), "lava without Flamefast");
            })
            .succeed();
    }

    @GameTest(description = "Permafrost blocks Frostbite and removes an existing one")
    public static void permafrostBlocksFrostbite(TestContext t) {
        TestPlayer wearer = t.player("Wearer", 0, 0);
        TestPlayer late = t.player("Late", 3, 0);
        wearer.equip(ModItems.AMULET_ICE_IMMUNITY);
        t.sequence()
            .then(() -> {
                wearer.entity()
                    .addPotionEffect(new PotionEffect(ModPotions.frost.id, 200));
                late.entity()
                    .addPotionEffect(new PotionEffect(ModPotions.frost.id, 200));
                t.check(
                    !wearer.entity()
                        .isPotionActive(ModPotions.frost),
                    "Frostbite should not apply with Permafrost");
                t.check(
                    late.entity()
                        .isPotionActive(ModPotions.frost),
                    "Frostbite should apply without Permafrost");
                late.equip(ModItems.AMULET_ICE_IMMUNITY);
            })
            .waitUntil(
                "Frostbite is removed once Permafrost is equipped",
                () -> !late.entity()
                    .isPotionActive(ModPotions.frost),
                3)
            .succeed();
    }

    @GameTest(description = "Wither Pearl blocks Wither and removes an existing one")
    public static void witherPearlBlocksWither(TestContext t) {
        TestPlayer wearer = t.player("Wearer", 0, 0);
        TestPlayer late = t.player("Late", 3, 0);
        wearer.equip(ModItems.AMULET_WITHER_IMMUNITY);
        t.sequence()
            .then(() -> {
                wearer.entity()
                    .addPotionEffect(new PotionEffect(Potion.wither.id, 200));
                late.entity()
                    .addPotionEffect(new PotionEffect(Potion.wither.id, 200));
                t.check(
                    !wearer.entity()
                        .isPotionActive(Potion.wither),
                    "Wither should not apply with Wither Pearl");
                t.check(
                    late.entity()
                        .isPotionActive(Potion.wither),
                    "Wither should apply without Wither Pearl");
                late.equip(ModItems.AMULET_WITHER_IMMUNITY);
            })
            .waitUntil(
                "Wither is removed once Wither Pearl is equipped",
                () -> !late.entity()
                    .isPotionActive(Potion.wither),
                3)
            .succeed();
    }

    @GameTest(description = "Frostbound cuts frost spell damage by 30%")
    public static void frostboundReducesFrostDamage(TestContext t) {
        TestPlayer wearer = t.player("Wearer", 0, 0);
        TestPlayer control = t.player("Control", 3, 0);
        wearer.equip(ModItems.AMULET_ICE_PROTECTION);
        t.sequence()
            .then(() -> {
                t.checkNear(2.8, wearer.hurt(SpellDamageType.FROST, 4), "frost spell damage with Frostbound");
                t.checkNear(4, wearer.hurt(SpellDamageType.MAGIC, 4), "magic spell damage with Frostbound");
                t.checkNear(4, control.hurt(SpellDamageType.FROST, 4), "frost spell damage without Frostbound");
            })
            .succeed();
    }

    @GameTest(description = "Channeling negates about 30% of shock spell hits and no others")
    public static void channelingNegatesShockHits(TestContext t) {
        TestPlayer wearer = t.player("Wearer", 0, 0);
        wearer.equip(ModItems.AMULET_CHANNELING);
        t.sequence()
            .then(() -> {
                int hits = 1000;
                int negated = 0, partial = 0;
                for (int i = 0; i < hits; i++) {
                    wearer.health(20);
                    float lost = wearer.hurt(SpellDamageType.SHOCK, 1);
                    if (lost == 0) negated++;
                    else if (Math.abs(lost - 1) > 0.01) partial++;
                    wearer.health(20);
                    t.checkNear(1, wearer.hurt(SpellDamageType.MAGIC, 1), "a magic hit with Channeling");
                }
                t.check(partial == 0, partial + " shock hits were reduced instead of negated or landing in full");
                t.checkBetween(240, 360, negated, "negated shock hits out of " + hits);
            })
            .succeed();
    }

    @GameTest(description = "Potential shocks about 20% of melee attackers")
    public static void potentialShocksMeleeAttackers(TestContext t) {
        TestPlayer wearer = t.player("Wearer", 0, 0);
        wearer.equip(ModItems.AMULET_POTENTIAL);
        EntitySpider spider = t.spawn(EntitySpider::new, 2, 0);
        t.sequence()
            .then(() -> {
                int hits = 500;
                int shocked = 0;
                for (int i = 0; i < hits; i++) {
                    spider.setHealth(spider.getMaxHealth());
                    spider.hurtResistantTime = 0;
                    wearer.health(20);
                    wearer.hurt(DamageSource.causeMobDamage(spider), 1);
                    if (spider.getHealth() < spider.getMaxHealth()) shocked++;
                }
                t.checkBetween(60, 140, shocked, "melee attackers shocked out of " + hits);
                spider.setHealth(spider.getMaxHealth());
                spider.hurtResistantTime = 0;
                for (int i = 0; i < 100; i++) {
                    wearer.hurt(SpellDamageType.MAGIC, 1);
                    wearer.health(20);
                }
                t.check(spider.getHealth() == spider.getMaxHealth(), "spell hits should never shock the spider");
            })
            .succeed();
    }

    @GameTest(description = "Enderbound teleports about 20% of melee attackers 8-16 blocks away")
    public static void enderboundTeleportsMeleeAttackers(TestContext t) {
        TestPlayer wearer = t.player("Wearer", 0, 0);
        wearer.equip(ModItems.AMULET_BANISHING);
        EntitySpider spider = t.spawn(EntitySpider::new, 2, 0);
        t.sequence()
            .then(() -> {
                int hits = 300;
                int teleported = 0;
                for (int i = 0; i < hits; i++) {
                    spider.setPositionAndUpdate(t.x(2), t.y(0), t.z(0));
                    wearer.health(20);
                    wearer.hurt(DamageSource.causeMobDamage(spider), 1);
                    double moved = Math.sqrt(
                        (spider.posX - t.x(2)) * (spider.posX - t.x(2))
                            + (spider.posZ - t.z(0)) * (spider.posZ - t.z(0)));
                    if (moved > 0.5) {
                        teleported++;
                        t.checkBetween(7, 17, moved, "teleport distance");
                    }
                }
                t.checkBetween(30, 90, teleported, "melee attackers teleported out of " + hits);
            })
            .succeed();
    }

    @GameTest(timeout = 300, description = "Recovery heals half a heart per 2 armour mana below half health")
    public static void recoveryHealsWithArmourMana(TestContext t) {
        TestPlayer wearer = t.player("Wearer", 0, 0);
        TestPlayer poor = t.player("Poor", 3, 0);
        TestPlayer healthy = t.player("Healthy", -3, 0);
        disableNaturalRegeneration(t);
        ItemWizardArmour hat = ModItems.WIZARD_HAT;
        wearer.wear(3, new ItemStack(hat))
            .health(8)
            .equip(ModItems.AMULET_RECOVERY);
        poor.wear(3, drained(hat, hat.getManaCapacity(new ItemStack(hat)) - 1))
            .health(8)
            .equip(ModItems.AMULET_RECOVERY);
        healthy.wear(3, new ItemStack(hat))
            .health(10)
            .equip(ModItems.AMULET_RECOVERY);
        int full = hat.getManaCapacity(new ItemStack(hat));
        t.sequence()
            .waitUntil("the wearer heals", () -> wearer.health() > 8, 60)
            .then(() -> {
                t.checkNear(9, wearer.health(), "health after one Recovery heal");
                t.check(mana(wearer, 3) == full - 2, "one heal should cost 2 mana, left " + mana(wearer, 3));
            })
            .waitTicks(110)
            .then(() -> {
                t.checkNear(8, poor.health(), "health with only 1 armour mana");
                t.check(mana(poor, 3) == 1, "insufficient mana should not be spent");
                t.checkNear(10, healthy.health(), "health at exactly half");
                t.check(mana(healthy, 3) == full, "no mana should be spent at half health");
            })
            .succeed();
    }

    @GameTest(description = "Transience triggers on about 25% of hits at 3 hearts or less")
    public static void transienceTriggersAtLowHealth(TestContext t) {
        TestPlayer low = t.player("Low", 0, 0);
        TestPlayer high = t.player("High", 3, 0);
        low.equip(ModItems.AMULET_TRANSIENCE);
        high.equip(ModItems.AMULET_TRANSIENCE);
        t.sequence()
            .then(() -> {
                int hits = 1000;
                int triggered = 0;
                for (int i = 0; i < hits; i++) {
                    low.entity()
                        .clearActivePotions();
                    low.health(6);
                    t.check(low.hurt(SpellDamageType.MAGIC, 0.5f) > 0, "the triggering hit should still land");
                    boolean transient_ = low.entity()
                        .isPotionActive(ModPotions.transience);
                    if (transient_) triggered++;
                    t.check(
                        transient_ == low.entity()
                            .isPotionActive(Potion.invisibility),
                        "Transience and invisibility should come together");
                    high.health(7);
                    high.hurt(SpellDamageType.MAGIC, 0.5f);
                }
                t.checkBetween(190, 310, triggered, "hits that triggered Transience out of " + hits);
                t.check(
                    !high.entity()
                        .isPotionActive(ModPotions.transience),
                    "Transience should not trigger above 3 hearts");
            })
            .succeed();
    }

    @GameTest(description = "Cloaking Flame cuts blockable damage by 75% inside your own or an ally's Ring of Fire")
    public static void cloakingFlameProtectsInsideAlliedRing(TestContext t) {
        TestPlayer owner = t.player("Owner", 2, 0);
        TestPlayer ally = t.player("Ally", 0, 2);
        TestPlayer stranger = t.player("Stranger", -2, 0);
        for (TestPlayer player : new TestPlayer[] { owner, ally, stranger }) {
            player.equip(ModItems.AMULET_FIRE_CLOAKING);
        }
        PlayerSpellData.getOrCreate(owner.entity())
            .setAllied(
                ally.entity()
                    .getUniqueID(),
                true);
        PlayerSpellData.getOrCreate(ally.entity())
            .setAllied(
                owner.entity()
                    .getUniqueID(),
                true);
        RingOfFireStats stats = RingOfFireStats.resolve(
            ResolvedSpellProfile.resolve(
                SpellDataManager.current()
                    .require(SpellIds.RING_OF_FIRE),
                SpellModifiers.empty()));
        t.spawn(w -> new EntityRingOfFire(w, OwnerIdentity.of(owner.entity()), t.x(0), t.y(0), t.z(0), stats), 0, 0);
        t.sequence()
            .then(() -> {
                t.checkNear(1, owner.hurt(SpellDamageType.MAGIC, 4), "a spell hit inside your own ring");
                t.checkNear(1, owner.hurt(DamageSource.anvil, 4), "a blockable non-spell hit inside your own ring");
                t.checkNear(4, owner.hurt(DamageSource.outOfWorld, 4), "unblockable damage inside your own ring");
                t.checkNear(1, ally.hurt(SpellDamageType.MAGIC, 4), "a hit inside an ally's ring");
                t.checkNear(4, stranger.hurt(SpellDamageType.MAGIC, 4), "a hit inside a stranger's ring");
                // A second ring over the first must not multiply the reduction.
                t.spawn(
                    w -> new EntityRingOfFire(w, OwnerIdentity.of(owner.entity()), t.x(0), t.y(0), t.z(0), stats),
                    0,
                    0);
                owner.health(20);
                t.checkNear(1, owner.hurt(SpellDamageType.MAGIC, 4), "a hit inside two overlapping rings");
                owner.teleport(t.x(4), t.y(0), t.z(0));
                t.checkNear(4, owner.hurt(SpellDamageType.MAGIC, 4), "a hit outside the ring");
            })
            .succeed();
    }

    @GameTest(description = "Esundor grants Ward II behind an Ice Barrier but not in front of it")
    public static void esundorWardsBehindIceBarrier(TestContext t) {
        TestPlayer behind = t.player("Behind", 0.8, -1);
        TestPlayer front = t.player("Front", 0, 1);
        TestPlayer control = t.player("Control", -0.8, -1);
        behind.equip(ModItems.AMULET_FROST_WARDING);
        front.equip(ModItems.AMULET_FROST_WARDING);
        // Yaw 0 faces south, so the caster's side, "behind", is north of the barrier.
        t.spawn(w -> {
            EntityIceBarrier barrier = new EntityIceBarrier(w);
            barrier.initializeBarrier(OwnerIdentity.of(behind.entity()), t.x(0), t.y(0), t.z(0), 400, 1f, 0, 0f);
            return barrier;
        }, 0, 0, 0f);
        t.sequence()
            .waitUntil(
                "the player behind the barrier is warded",
                () -> behind.entity()
                    .isPotionActive(ModPotions.ward),
                90)
            .then(() -> {
                t.check(
                    behind.entity()
                        .getActivePotionEffect(ModPotions.ward)
                        .getAmplifier() == 1,
                    "the ward should be Ward II");
                t.check(
                    !front.entity()
                        .isPotionActive(ModPotions.ward),
                    "the player in front should not be warded");
                t.check(
                    !control.entity()
                        .isPotionActive(ModPotions.ward),
                    "a player without Esundor should not be warded");
            })
            .succeed();
    }

    @GameTest(description = "The Lich moves about 15% of hits to your own minion within 5 blocks")
    public static void lichTransfersHitsToOwnMinion(TestContext t) {
        TestPlayer wearer = t.player("Wearer", 0, 0);
        TestPlayer distant = t.player("Distant", -6, 0);
        wearer.equip(ModItems.AMULET_LICH);
        distant.equip(ModItems.AMULET_LICH);
        EntitySpiderMinion near = t
            .spawn(w -> new EntitySpiderMinion(w, OwnerIdentity.of(wearer.entity()), 0, 1, 1), 2, 0);
        t.spawn(w -> new EntitySpiderMinion(w, OwnerIdentity.of(distant.entity()), 0, 1, 1), -6, 6);
        t.sequence()
            .then(() -> {
                int hits = 1000;
                int transferred = 0;
                for (int i = 0; i < hits; i++) {
                    wearer.health(20);
                    near.setHealth(near.getMaxHealth());
                    near.hurtResistantTime = 0;
                    float lost = wearer.hurt(SpellDamageType.MAGIC, 1);
                    if (lost == 0) {
                        transferred++;
                        t.check(near.getHealth() < near.getMaxHealth(), "a cancelled hit should hurt the minion");
                    } else {
                        t.checkNear(1, lost, "a hit that was not transferred");
                    }
                }
                t.checkBetween(110, 190, transferred, "hits transferred out of " + hits);
                for (int i = 0; i < 200; i++) {
                    distant.health(20);
                    t.checkNear(1, distant.hurt(SpellDamageType.MAGIC, 1), "a hit with the only minion 6 blocks away");
                }
            })
            .succeed();
    }

    @GameTest(timeout = 300, description = "Windfeather glides about half of all falls and prevents their damage")
    public static void windfeatherGlidesHalfOfFalls(TestContext t) {
        List<TestPlayer> wearers = new ArrayList<>();
        for (int x = -8; x <= 8; x += 4) {
            for (int z = -6; z <= 6; z += 4) {
                wearers.add(faller(t, "Fall", x, z).equip(ModItems.AMULET_GLIDE));
            }
        }
        TestPlayer control = faller(t, "Control", 10, 10);
        List<TestPlayer> everyone = new ArrayList<>(wearers);
        everyone.add(control);
        Map<TestPlayer, Long> landed = new HashMap<>();
        t.always("tracking landings", () -> {
            for (TestPlayer player : everyone) {
                if (t.tick() > 2 && player.entity().onGround && !landed.containsKey(player))
                    landed.put(player, t.tick());
            }
            return true;
        });
        t.sequence()
            .waitUntil("everyone lands", () -> landed.size() == everyone.size(), 200)
            .then(() -> {
                int gliders = 0;
                for (TestPlayer player : wearers) {
                    if (landed.get(player) > 40) {
                        gliders++;
                        t.checkNear(20, player.health(), "a glider's health after landing");
                    } else {
                        t.check(player.health() < 20, "a 9-block fall without a glide should hurt");
                    }
                }
                t.check(landed.get(control) <= 40, "a player without Windfeather should not glide");
                t.checkBetween(3, wearers.size() - 3, gliders, "gliders out of " + wearers.size());
            })
            .succeed();
    }

    @GameTest(timeout = 200, description = "Taking Windfeather off ends its glide")
    public static void windfeatherGlideEndsWhenUnequipped(TestContext t) {
        List<TestPlayer> wearers = new ArrayList<>();
        for (int x = -8; x <= 8; x += 4) {
            for (int z = -4; z <= 4; z += 4) {
                wearers.add(faller(t, "Fall", x, z).equip(ModItems.AMULET_GLIDE));
            }
        }
        List<TestPlayer> gliders = new ArrayList<>();
        t.sequence()
            .waitTicks(35)
            .then(() -> {
                // Free fall lands within about 25 ticks; anyone still above the floor is gliding.
                for (TestPlayer player : wearers) {
                    if (!player.entity().onGround) gliders.add(player);
                    player.unequip(ModItems.AMULET_GLIDE);
                }
                t.check(!gliders.isEmpty(), "at least one of " + wearers.size() + " falls should glide");
            })
            .waitUntil("the gliders drop once unequipped", () -> {
                for (TestPlayer player : gliders) if (!player.entity().onGround) return false;
                return true;
            }, 20)
            .succeed();
    }

    @GameTest(description = "Anchoring blocks Telekinesis disarming and Banish, which still work on others")
    public static void anchoringBlocksDisarmAndBanish(TestContext t) {
        TestPlayer caster = t.player("Caster", 0, -4);
        TestPlayer anchored = t.player("Anchored", -2, 0);
        TestPlayer free = t.player("Free", 2, 0);
        anchored.equip(ModItems.AMULET_ANCHORING)
            .hold(0, new ItemStack(Items.iron_sword));
        free.hold(0, new ItemStack(Items.iron_sword));
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                caster.lookAt(anchored.entity());
                SpellCasting.castCommand(caster.entity(), SpellIds.TELEKINESIS);
                t.check(
                    anchored.entity()
                        .getHeldItem() != null,
                    "Telekinesis should not disarm an anchored player");
                caster.lookAt(free.entity());
                t.check(
                    SpellCasting.castCommand(caster.entity(), SpellIds.TELEKINESIS)
                        .isSuccess(),
                    "Telekinesis should work on a free player");
                t.check(
                    free.entity()
                        .getHeldItem() == null,
                    "Telekinesis should disarm a free player");
                double ax = anchored.entity().posX, az = anchored.entity().posZ;
                caster.lookAt(anchored.entity());
                SpellCasting.castCommand(caster.entity(), SpellIds.BANISH);
                t.checkNear(ax, anchored.entity().posX, "an anchored player's x after Banish");
                t.checkNear(az, anchored.entity().posZ, "an anchored player's z after Banish");
                double fx = free.entity().posX, fz = free.entity().posZ;
                caster.lookAt(free.entity());
                SpellCasting.castCommand(caster.entity(), SpellIds.BANISH);
                double moved = Math.hypot(free.entity().posX - fx, free.entity().posZ - fz);
                t.check(moved > 7, "Banish should move a free player 8-16 blocks, moved " + moved);
            })
            .succeed();
    }

    @GameTest(description = "Hyeleth's raises a paid Shield for 3 seconds against a frontal arrow only")
    public static void hyelethShieldsAgainstFrontalArrows(TestContext t) {
        TestPlayer wearer = t.player("Wearer", -4, 0)
            .face(0);
        TestPlayer turned = t.player("Turned", 0, 0)
            .face(180);
        TestPlayer control = t.player("Control", 4, 0)
            .face(0);
        ItemStack wand = wand(ModItems.APPRENTICE_WAND, SpellIds.SHIELD);
        int full = ((WandItem) wand.getItem()).getMana(wand);
        wearer.carry(2, wand)
            .equip(ModItems.AMULET_AUTO_SHIELD);
        turned.carry(2, wand(ModItems.APPRENTICE_WAND, SpellIds.SHIELD))
            .equip(ModItems.AMULET_AUTO_SHIELD);
        control.carry(2, wand(ModItems.APPRENTICE_WAND, SpellIds.SHIELD));
        long[] raised = new long[1];
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                // Every arrow flies north toward its player from 4 blocks south, which is behind Turned.
                for (TestPlayer player : new TestPlayer[] { wearer, turned, control }) arrowFromSouth(t, player);
            })
            .waitUntil("the wearer's shield rises", () -> shieldUp(wearer), 5)
            .then(() -> {
                raised[0] = t.tick();
                t.check(!shieldUp(turned), "an arrow from behind should not raise a shield");
                t.check(!shieldUp(control), "a player without Hyeleth's should get no shield");
            })
            .waitUntil("the shield drops", () -> !shieldUp(wearer), 80)
            .then(() -> {
                t.checkBetween(55, 65, t.tick() - raised[0], "ticks the shield stayed up");
                int spent = full - ((WandItem) wand.getItem()).getMana(wand);
                t.checkBetween(1, 15, spent, "mana spent on a 3 second shield");
                t.check(wearer.entity().inventory.currentItem == 0, "the selected hotbar slot should not change");
                t.check(
                    WandData.getSelectedSlot(wand, ((WandItem) wand.getItem()).getSpellSlotCount(wand)) == 0,
                    "the wand's selected spell should not change");
            })
            .succeed();
    }

    @GameTest(description = "Taking Hyeleth's off drops its shield at once")
    public static void hyelethShieldEndsWhenUnequipped(TestContext t) {
        TestPlayer wearer = t.player("Wearer", 0, 0)
            .face(0);
        wearer.carry(2, wand(ModItems.APPRENTICE_WAND, SpellIds.SHIELD))
            .equip(ModItems.AMULET_AUTO_SHIELD);
        t.sequence()
            .waitTicks(2)
            .then(() -> arrowFromSouth(t, wearer))
            .waitUntil("the shield rises", () -> shieldUp(wearer), 5)
            .then(() -> wearer.unequip(ModItems.AMULET_AUTO_SHIELD))
            .waitUntil("the shield drops", () -> !shieldUp(wearer), 3)
            .succeed();
    }

    @GameTest(timeout = 400, description = "The Immortal revives you with the wand it held back, paying for the spell")
    public static void immortalRevivesWithEscrowedWand(TestContext t) {
        withoutLimbo(t);
        withoutGraves(t);
        TestPlayer player = t.player("Immortal", 0, 0)
            .list();
        player.carry(1, wand(ModItems.MASTER_WAND, SpellIds.RESURRECTION))
            .carry(5, new ItemStack(Blocks.dirt))
            .equip(ModItems.AMULET_RESURRECTION);
        EntityPlayerMP dead = player.entity();
        double[] at = new double[3];
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                at[0] = dead.posX;
                at[1] = dead.posY;
                at[2] = dead.posZ;
                dead.attackEntityFrom(DamageSource.generic, 1000);
                t.check(!dead.isEntityAlive(), "the player should die");
                t.check(droppedItems(t, ModItems.MASTER_WAND) == 0, "the Resurrection wand should be held back");
                t.check(droppedItems(t, Item.getItemFromBlock(Blocks.dirt)) == 1, "other items should drop");
            })
            .waitTicks(100)
            .then(() -> {
                AmuletResurrection.request(dead);
                t.check(revived(t, dead) == null, "the revival should wait for the spell's delay");
            })
            .waitTicks(110)
            .then(() -> {
                AmuletResurrection.request(dead);
                EntityPlayerMP alive = revived(t, dead);
                t.check(alive != null, "the player should be revived once the delay is over");
                t.adopt(alive);
                t.checkNear(alive.getMaxHealth() / 2, alive.getHealth(), "health after revival");
                t.check(
                    Math.abs(alive.posX - at[0]) < 1 && Math.abs(alive.posY - at[1]) < 1
                        && Math.abs(alive.posZ - at[2]) < 1,
                    "the player should come back where they died");
                List<ItemStack> wands = carried(alive, ModItems.MASTER_WAND);
                t.check(wands.size() == 1, "exactly one wand should come back, got " + wands.size());
                ItemStack wand = wands.get(0);
                WandItem item = (WandItem) wand.getItem();
                t.check(
                    item.getMana(wand) == item.getManaCapacity(wand) - 150,
                    "the revival should cost 150 mana, wand has " + item.getMana(wand));
                t.check(
                    WandData.getCooldown(wand, item.getSpellSlotCount(wand), 1) > 0,
                    "Resurrection should be on cooldown");
                t.check(droppedItems(t, ModItems.MASTER_WAND) == 0, "no copy of the wand should be dropped");
                t.check(
                    !dead.getEntityData()
                        .hasKey("uraltezauberImmortal"),
                    "the escrow should be cleared");
            })
            .succeed();
    }

    @GameTest(timeout = 100, description = "Respawning normally drops the wand the Immortal held back")
    public static void immortalReleasesWandOnNormalRespawn(TestContext t) {
        withoutLimbo(t);
        withoutGraves(t);
        TestPlayer player = t.player("Immortal", 0, 0)
            .list();
        player.carry(1, wand(ModItems.MASTER_WAND, SpellIds.RESURRECTION))
            .equip(ModItems.AMULET_RESURRECTION);
        EntityPlayerMP dead = player.entity();
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                dead.attackEntityFrom(DamageSource.generic, 1000);
                t.check(droppedItems(t, ModItems.MASTER_WAND) == 0, "the Resurrection wand should be held back");
                EntityPlayerMP respawned = MinecraftServer.getServer()
                    .getConfigurationManager()
                    .respawnPlayer(dead, 0, false);
                t.adopt(respawned);
                t.check(droppedItems(t, ModItems.MASTER_WAND) == 1, "respawning should drop the held-back wand");
                t.check(carried(respawned, ModItems.MASTER_WAND).isEmpty(), "the respawned player has no wand");
            })
            .succeed();
    }

    @GameTest(timeout = 400, description = "Without a usable Resurrection wand the Immortal does nothing")
    public static void immortalNeedsUsableWand(TestContext t) {
        withoutLimbo(t);
        withoutGraves(t);
        TestPlayer player = t.player("Immortal", 0, 0)
            .list();
        ItemStack drained = wand(ModItems.MASTER_WAND, SpellIds.RESURRECTION);
        ((WandItem) drained.getItem()).setMana(drained, 100);
        player.carry(1, drained)
            .equip(ModItems.AMULET_RESURRECTION);
        EntityPlayerMP dead = player.entity();
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                dead.attackEntityFrom(DamageSource.generic, 1000);
                t.check(droppedItems(t, ModItems.MASTER_WAND) == 1, "a wand without enough mana is not held back");
            })
            .waitTicks(210)
            .then(() -> {
                AmuletResurrection.request(dead);
                t.check(revived(t, dead) == null, "there should be no revival without a usable wand");
            })
            .succeed();
    }

    @GameTest(description = "Vitality turns overheal from healing spells into absorption, without stacking")
    public static void vitalityTurnsOverhealIntoAbsorption(TestContext t) {
        TestPlayer wearer = t.player("Wearer", 0, 0);
        TestPlayer control = t.player("Control", 3, 0);
        TestPlayer shielded = t.player("Shielded", -3, 0);
        TestPlayer full = t.player("Full", 0, 3);
        TestPlayer greater = t.player("Greater", 0, -3);
        for (TestPlayer player : new TestPlayer[] { wearer, shielded, full, greater }) {
            player.equip(ModItems.AMULET_ABSORPTION);
        }
        t.sequence()
            .waitTicks(1)
            .then(() -> {
                wearer.health(18);
                cast(t, wearer, SpellIds.HEAL);
                t.checkNear(20, wearer.health(), "health after Heal");
                t.checkNear(2, absorption(wearer), "absorption from 18 + 4 healing");
                wearer.health(18);
                cast(t, wearer, SpellIds.HEAL);
                t.checkNear(2, absorption(wearer), "absorption after a second Heal, which should not stack");
                wearer.entity()
                    .heal(4);
                t.checkNear(2, absorption(wearer), "absorption after non-spell healing at full health");

                control.health(18);
                cast(t, control, SpellIds.HEAL);
                t.checkNear(0, absorption(control), "absorption without Vitality");

                shielded.health(18);
                shielded.entity()
                    .setAbsorptionAmount(3);
                cast(t, shielded, SpellIds.HEAL);
                t.checkNear(3, absorption(shielded), "a larger existing absorption should be kept");

                t.check(
                    !SpellCasting.castCommand(full.entity(), SpellIds.HEAL)
                        .isSuccess(),
                    "Heal at full health should fail");
                t.checkNear(0, absorption(full), "absorption after healing at full health");

                greater.health(16);
                cast(t, greater, SpellIds.GREATER_HEAL);
                t.checkNear(4, absorption(greater), "absorption from 16 + 8 healing");
            })
            .succeed();
    }

    @GameTest(timeout = 400, description = "After a void death the Immortal revives you where you fell from")
    public static void immortalRevivesAboveVoidOnSpectralBlock(TestContext t) {
        withoutLimbo(t);
        withoutGraves(t);
        voidShaft(t, 4, 0);
        TestPlayer player = t.player("Immortal", 2, 0)
            .list();
        player.carry(1, wand(ModItems.MASTER_WAND, SpellIds.RESURRECTION))
            .equip(ModItems.AMULET_RESURRECTION);
        EntityPlayerMP dead = player.entity();
        int bx = MathHelper.floor_double(t.x(4)), by = MathHelper.floor_double(t.y(-1)),
            bz = MathHelper.floor_double(t.z(0));
        t.sequence()
            .waitTicks(3)
            .then(() -> {
                // Over the shaft, below the world, as a fall into the void ends.
                player.teleport(t.x(4), -70, t.z(0));
                dead.attackEntityFrom(DamageSource.outOfWorld, 1000);
                t.check(!dead.isEntityAlive(), "the player should die in the void");
            })
            .waitTicks(205)
            .then(() -> {
                AmuletResurrection.request(dead);
                EntityPlayerMP alive = revived(t, dead);
                t.check(alive != null, "the player should be revived");
                t.adopt(alive);
                t.checkNear(t.y(0), alive.boundingBox.minY, "the revived player's height");
                t.check(
                    Math.abs(alive.posX - t.x(4)) < 1 && Math.abs(alive.posZ - t.z(0)) < 1,
                    "the player should come back above where they fell");
                t.check(
                    t.world()
                        .getBlock(bx, by, bz) == ModBlocks.SPECTRAL_BLOCK,
                    "a spectral block should be under the player");
                t.check(
                    t.world()
                        .getTileEntity(bx, by, bz) instanceof TileEntityExpiringSpellBlock block
                        && block.getLifetimeTicks() == 1200,
                    "the spectral block should last 60 seconds");
            })
            .waitTicks(20)
            .then(() -> {
                EntityPlayerMP alive = revived(t, dead);
                t.check(alive.onGround, "the player should stand on the spectral block");
                t.checkNear(t.y(0), alive.boundingBox.minY, "height after standing for a second");
            })
            .succeed();
    }

    @GameTest(timeout = 500, description = "Revived far from spawn and other players, you stay in the world")
    public static void immortalRevivalAloneKeepsThePlayerInTheWorld(TestContext t) {
        withoutLimbo(t);
        withoutGraves(t);
        TestPlayer player = t.player("Immortal", 0, 0)
            .list();
        player.carry(1, wand(ModItems.MASTER_WAND, SpellIds.RESURRECTION))
            .equip(ModItems.AMULET_RESURRECTION);
        EntityPlayerMP dead = player.entity();
        // Far from the spawn chunks and the arena, so nothing but the player keeps the area loaded.
        int fx = MathHelper.floor_double(t.x(1000)), fz = MathHelper.floor_double(t.z(0));
        EntityPlayerMP[] alive = new EntityPlayerMP[1];
        t.sequence()
            .waitTicks(2)
            .then(
                () -> player.teleport(
                    fx + 0.5,
                    t.world()
                        .getTopSolidOrLiquidBlock(fx, fz),
                    fz + 0.5))
            .waitTicks(10)
            .then(() -> dead.attackEntityFrom(DamageSource.generic, 1000))
            .waitTicks(205)
            .then(() -> {
                AmuletResurrection.request(dead);
                alive[0] = revived(t, dead);
                t.check(alive[0] != null, "the player should be revived");
                // The worst order a server can take before the client confirms the move: the world updates the
                // player once, then unloads every chunk respawning abandoned.
                t.world()
                    .updateEntity(alive[0]);
                for (int i = 0; i < 10; i++) t.world().theChunkProviderServer.unloadQueuedChunks();
                t.adopt(alive[0]);
            })
            .waitTicks(5)
            .then(
                () -> t.check(
                    t.world().loadedEntityList.contains(alive[0]),
                    "the revived player should still be in the world's entity list"))
            .waitUntil(
                "the chunk the revived player stands in is sent to them",
                () -> t.world()
                    .getPlayerManager()
                    .isPlayerWatchingChunk(
                        alive[0],
                        MathHelper.floor_double(alive[0].posX) >> 4,
                        MathHelper.floor_double(alive[0].posZ) >> 4),
                100)
            .succeed();
    }

    @GameTest(timeout = 400, description = "Revived in mid-air with nothing below, you stand on a spectral block")
    public static void immortalRevivalInMidAirStandsOnSpectralBlock(TestContext t) {
        withoutLimbo(t);
        withoutGraves(t);
        TestPlayer player = t.player("Immortal", 0, 0)
            .list();
        player.carry(1, wand(ModItems.MASTER_WAND, SpellIds.RESURRECTION))
            .equip(ModItems.AMULET_RESURRECTION);
        EntityPlayerMP dead = player.entity();
        int bx = MathHelper.floor_double(t.x(0)), by = MathHelper.floor_double(t.y(29)),
            bz = MathHelper.floor_double(t.z(0));
        t.cleanup(
            () -> t.world()
                .setBlockToAir(bx, by, bz));
        EntityPlayerMP[] alive = new EntityPlayerMP[1];
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                player.teleport(t.x(0), t.y(30), t.z(0));
                dead.attackEntityFrom(DamageSource.generic, 1000);
            })
            .waitTicks(205)
            .then(() -> {
                AmuletResurrection.request(dead);
                alive[0] = revived(t, dead);
                t.check(alive[0] != null, "the player should be revived");
                t.adopt(alive[0]);
                t.check(
                    t.world()
                        .getBlock(bx, by, bz) == ModBlocks.SPECTRAL_BLOCK,
                    "a spectral block should be under the player");
            })
            .waitTicks(20)
            .then(() -> t.checkNear(t.y(30), alive[0].boundingBox.minY, "height after standing for a second"))
            .succeed();
    }

    @GameTest(description = "When another mod cancels a death the Immortal saw, it gives the held-back wand back")
    public static void immortalReleasesWandWhenDeathIsCancelledLate(TestContext t) {
        withoutLimbo(t);
        withoutGraves(t);
        TestPlayer player = t.player("Immortal", 0, 0)
            .list();
        player.carry(1, wand(ModItems.MASTER_WAND, SpellIds.RESURRECTION))
            .equip(ModItems.AMULET_RESURRECTION);
        LateDeathDiverter diverter = new LateDeathDiverter(player.entity());
        MinecraftForge.EVENT_BUS.register(diverter);
        t.cleanup(() -> MinecraftForge.EVENT_BUS.unregister(diverter));
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                player.entity()
                    .attackEntityFrom(DamageSource.generic, 1000);
                t.check(
                    player.entity()
                        .isEntityAlive(),
                    "the diverting listener should save the player");
            })
            .waitTicks(2)
            .then(() -> {
                t.check(
                    !player.entity()
                        .getEntityData()
                        .hasKey("uraltezauberImmortal"),
                    "the Immortal should forget a death that did not happen");
                t.check(
                    droppedItems(t, ModItems.MASTER_WAND) == 1,
                    "the held-back wand should lie with the other drops, but " + droppedItems(t, ModItems.MASTER_WAND)
                        + " lie there and "
                        + carried(player.entity(), ModItems.MASTER_WAND).size()
                        + " are carried");
            })
            .succeed();
    }

    /**
     * Mimics Dimensional Doors' Limbo for a player whose death was already seen by Uralte Zauber's own listeners:
     * drops everything through a PlayerDropsEvent, then cancels the death. Public, as Forge's event bus requires.
     */
    public static final class LateDeathDiverter {

        private final EntityPlayerMP target;

        LateDeathDiverter(EntityPlayerMP target) {
            this.target = target;
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void death(LivingDeathEvent event) {
            if (event.entityLiving != target) return;
            target.captureDrops = true;
            target.capturedDrops.clear();
            target.inventory.dropAllItems();
            target.captureDrops = false;
            PlayerDropsEvent drops = new PlayerDropsEvent(target, event.source, target.capturedDrops, false);
            if (!MinecraftForge.EVENT_BUS.post(drops)) {
                for (EntityItem item : target.capturedDrops) target.joinEntityItemWithWorld(item);
            }
            target.setHealth(target.getMaxHealth());
            event.setCanceled(true);
        }
    }

    /** Opens a one-block shaft from the arena floor down through the bottom of the world, restored afterwards. */
    private static void voidShaft(TestContext t, int dx, int dz) {
        int x = MathHelper.floor_double(t.x(dx)), z = MathHelper.floor_double(t.z(dz));
        World world = t.world();
        for (int y = MathHelper.floor_double(t.y(-1)); y >= 0; y--) {
            Block block = world.getBlock(x, y, z);
            int meta = world.getBlockMetadata(x, y, z);
            int level = y;
            t.cleanup(() -> world.setBlock(x, level, z, block, meta, 2));
            world.setBlock(x, y, z, Blocks.air, 0, 2);
        }
    }

    /** OpenBlocks would gather the drops a test expects on the ground into a grave. */
    static void withoutGraves(TestContext t) {
        GameRules rules = t.world()
            .getGameRules();
        String previous = rules.getGameRuleStringValue("openblocks:spawn_graves");
        rules.setOrCreateGameRule("openblocks:spawn_graves", "false");
        t.cleanup(() -> rules.setOrCreateGameRule("openblocks:spawn_graves", previous));
    }

    /** Dimensional Doors' Universal Limbo would divert every death a test expects to happen. */
    static void withoutLimbo(TestContext t) {
        if (Loader.isModLoaded("dimdoors")) DimDoorsGameTests.universalLimbo(t, false);
    }

    /** A test player 9 blocks above the floor, looking straight down so a glide doesn't carry it away. */
    private static TestPlayer faller(TestContext t, String name, double dx, double dz) {
        TestPlayer player = t.player(name, dx, dz);
        return player.teleport(t.x(dx), t.y(9), t.z(dz))
            .face(0, 90);
    }

    private static void arrowFromSouth(TestContext t, TestPlayer player) {
        EntityArrow arrow = new EntityArrow(
            t.world(),
            player.entity().posX,
            player.entity().posY + 1,
            player.entity().posZ + 4);
        arrow.setThrowableHeading(0, 0, -1, 1.5f, 0f);
        t.world()
            .spawnEntityInWorld(arrow);
        t.track(arrow);
    }

    private static boolean shieldUp(TestPlayer player) {
        PlayerSpellData data = PlayerSpellData.get(player.entity());
        return data != null
            && player.entity().worldObj.getEntityByID(data.getActiveShieldId()) instanceof EntityShield shield
            && !shield.isDead
            && shield.isAutomatic();
    }

    static ItemStack wand(Item item, ResourceLocation spell) {
        ItemStack stack = new ItemStack(item);
        WandItem wand = (WandItem) item;
        WandData.setSpell(stack, wand.getManaCapacity(stack), wand.getSpellSlotCount(stack), 1, spell);
        wand.setMana(stack, wand.getManaCapacity(stack));
        return stack;
    }

    private static void cast(TestContext t, TestPlayer player, ResourceLocation spell) {
        SpellCastResult result = SpellCasting.castCommand(player.entity(), spell);
        t.check(result.isSuccess(), spell + " should succeed, got " + result);
    }

    private static float absorption(TestPlayer player) {
        return player.entity()
            .getAbsorptionAmount();
    }

    /** The live player sharing a dead test player's UUID, if Resurrection or a respawn replaced it. */
    static EntityPlayerMP revived(TestContext t, EntityPlayerMP dead) {
        for (Object candidate : MinecraftServer.getServer()
            .getConfigurationManager().playerEntityList) {
            EntityPlayerMP player = (EntityPlayerMP) candidate;
            if (player != dead && player.getUniqueID()
                .equals(dead.getUniqueID()) && player.isEntityAlive()) return player;
        }
        return null;
    }

    static List<ItemStack> carried(EntityPlayerMP player, Item item) {
        List<ItemStack> stacks = new ArrayList<>();
        for (ItemStack stack : player.inventory.mainInventory)
            if (stack != null && stack.getItem() == item) stacks.add(stack);
        return stacks;
    }

    static int droppedItems(TestContext t, Item item) {
        int count = 0;
        for (Object candidate : t.world().loadedEntityList) {
            if (candidate instanceof EntityItem drop && !drop.isDead
                && drop.getEntityItem()
                    .getItem() == item
                && Math.abs(drop.posX - t.x(0)) < 16
                && Math.abs(drop.posZ - t.z(0)) < 16) count++;
        }
        return count;
    }

    private static void disableNaturalRegeneration(TestContext t) {
        GameRules rules = t.world()
            .getGameRules();
        String previous = rules.getGameRuleStringValue("naturalRegeneration");
        rules.setOrCreateGameRule("naturalRegeneration", "false");
        t.cleanup(() -> rules.setOrCreateGameRule("naturalRegeneration", previous));
    }

    private static ItemStack drained(ItemWizardArmour armour, int missing) {
        ItemStack stack = new ItemStack(armour);
        armour.setMana(stack, armour.getManaCapacity(stack) - missing);
        return stack;
    }

    private static int mana(TestPlayer player, int slot) {
        ItemStack stack = player.entity().inventory.armorInventory[slot];
        return ((ItemWizardArmour) stack.getItem()).getMana(stack);
    }

    private static int fullMana(TestPlayer player, int slot) {
        ItemStack stack = player.entity().inventory.armorInventory[slot];
        return ((ItemWizardArmour) stack.getItem()).getManaCapacity(stack);
    }
}
