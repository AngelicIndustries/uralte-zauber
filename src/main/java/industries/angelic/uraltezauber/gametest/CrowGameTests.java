package industries.angelic.uraltezauber.gametest;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import industries.angelic.uraltezauber.api.spell.event.SpellDiscoverEvent;
import industries.angelic.uraltezauber.common.block.ModBlocks;
import industries.angelic.uraltezauber.common.command.CommandMagic;
import industries.angelic.uraltezauber.common.entity.EntityJournalCrow;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.player.PlayerSpellData;
import industries.angelic.uraltezauber.common.player.SpellDiscovery;
import industries.angelic.uraltezauber.common.spell.SpellIds;

public final class CrowGameTests {

    private CrowGameTests() {}

    private static EntityJournalCrow crow(TestContext t) {
        for (Object object : t.world().loadedEntityList) if (object instanceof EntityJournalCrow bird && !bird.isDead
            && bird.getDistanceSq(t.x(0), t.y(0), t.z(0)) < 400) return bird;
        return null;
    }

    @GameTest(description = "A wild crow trades its journal once with the player who attracted it", timeout = 500)
    public static void barter(TestContext t) {
        TestPlayer mage = t.player("Offering", 0, 0)
            .hold(0, new ItemStack(ModBlocks.CRYSTAL_FLOWER));
        TestPlayer guest = t.player("Bystander", 1, 0);
        PlayerSpellData data = PlayerSpellData.getOrCreate(mage.entity());
        t.setBlock(0, 3, 0, Blocks.stone);
        t.sequence()
            .waitTicks(50)
            .then(() -> {
                t.check(crow(t) == null, "no indoor visit");
                mage.hold(0, null);
                t.setBlock(0, 3, 0, Blocks.air);
            })
            .waitTicks(25)
            .then(() -> {
                t.check(crow(t) == null, "a discarded flower does not summon a crow");
                mage.hold(0, new ItemStack(ModBlocks.CRYSTAL_FLOWER));
            })
            .waitTicks(95)
            .then(() -> t.check(crow(t) == null, "the crow gives the player time after picking up the flower"))
            .waitUntil("landed", () -> crow(t) != null && crow(t).onGround, 125)
            .then(() -> {
                EntityJournalCrow bird = t.track(crow(t));
                t.check(
                    bird.getHeldItem()
                        .getItem() == ModItems.ARCANE_JOURNAL,
                    "journal in beak");
                bird.interactFirst(mage.entity());
                t.check(
                    !data.receivedJournal() && mage.entity()
                        .getHeldItem().stackSize == 1,
                    "flower is not payment");
                t.check(bird.refusalYaw(0.75F) > 0, "a flower starts the refusal");
            })
            .waitTicks(6)
            .then(() -> {
                EntityJournalCrow bird = crow(t);
                t.check(bird.refusalYaw(0) < 0, "head turned back the other way");
                bird.interactFirst(mage.entity());
                t.check(bird.refusalYaw(0) < 0, "held clicks do not restart the shake");
            })
            .waitTicks(12)
            .then(() -> {
                EntityJournalCrow bird = crow(t);
                t.check(bird.refusalYaw(0) == 0, "shake settled");
                mage.hold(0, null);
                bird.interactFirst(mage.entity());
                t.check(bird.refusalYaw(.75F) > 0, "empty hands also get a refusal");
                guest.hold(0, new ItemStack(ModItems.MAGIC_CRYSTAL));
                bird.interactFirst(guest.entity());
                t.check(
                    !data.receivedJournal() && guest.entity()
                        .getHeldItem() != null,
                    "other player cannot trade");
                guest.hold(0, null);
                mage.hold(0, new ItemStack(ModItems.MAGIC_CRYSTAL, 2, 1));
            })
            .waitUntil("hopped toward the crystal", () -> crow(t) != null && mage.distanceTo(crow(t)) < 2.1, 70)
            .then(() -> {
                EntityJournalCrow bird = crow(t);
                t.check(bird.interactFirst(mage.entity()), "accepted the crystal");
                bird.interactFirst(mage.entity());
                t.check(
                    mage.entity()
                        .getHeldItem().stackSize == 1,
                    "took one crystal");
                t.check(
                    bird.getHeldItem()
                        .getItem() == ModItems.MAGIC_CRYSTAL
                        && bird.getHeldItem()
                            .getItemDamage() == 1,
                    "crystal in beak");
                int books = 0;
                for (Object object : t.world().loadedEntityList)
                    if (object instanceof EntityItem drop && drop.getEntityItem()
                        .getItem() == ModItems.ARCANE_JOURNAL && drop.getDistanceSqToEntity(mage.entity()) < 16) {
                            books++;
                            t.track(drop);
                        }
                t.check(books == 1 && data.receivedJournal() && !data.isAwakened(), "one journal, no awakening");
                PlayerSpellData clone = new PlayerSpellData();
                clone.copyDurableFrom(data);
                t.check(clone.receivedJournal(), "the exchange survives respawn");
            })
            .waitTicks(14)
            .then(() -> t.check(crow(t) != null && crow(t).isFlying(), "flew away with the crystal"))
            .waitTicks(61)
            .then(() -> t.check(crow(t) == null, "no repeat visit"))
            .succeed();
    }

    @GameTest(description = "Resetting the intro replays the visit and Awakening with a known spell", timeout = 450)
    public static void resetIntro(TestContext t) {
        TestPlayer mage = t.player("Replay", 0, 0)
            .list()
            .hold(0, new ItemStack(ModItems.MAGIC_CRYSTAL, 2));
        PlayerSpellData data = PlayerSpellData.getOrCreate(mage.entity());
        t.sequence()
            .waitUntil("first landing", () -> crow(t) != null && crow(t).onGround, 220)
            .then(() -> {
                EntityJournalCrow bird = t.track(crow(t));
                bird.interactFirst(mage.entity());
                SpellDiscovery.discover(mage.entity(), SpellIds.MAGIC_MISSILE, SpellDiscoverEvent.Source.CASTING);
                t.check(data.receivedJournal() && data.isAwakened(), "completed intro");
                t.check(
                    mage.entity()
                        .func_147099_x()
                        .hasAchievementUnlocked(SpellDiscovery.AWAKENING),
                    "first award");

                new CommandMagic().processCommand(mage.entity(), new String[] { "reset", "intro" });
                t.check(bird.isDead, "dismissed the departing crow");
                t.check(!data.receivedJournal() && !data.isAwakened(), "intro reset");
                t.check(
                    !mage.entity()
                        .func_147099_x()
                        .hasAchievementUnlocked(SpellDiscovery.AWAKENING),
                    "award reset");
                t.check(
                    data.getJournalSpells()
                        .contains(SpellIds.MAGIC_MISSILE),
                    "kept the journal entry");
                t.check(
                    mage.entity()
                        .getHeldItem().stackSize == 1,
                    "kept the remaining crystal");
            })
            .waitTicks(95)
            .then(() -> t.check(crow(t) == null, "fresh approach delay"))
            .waitUntil("return landing", () -> crow(t) != null && crow(t).onGround, 125)
            .then(() -> {
                t.track(crow(t))
                    .interactFirst(mage.entity());
                SpellDiscovery.discover(mage.entity(), SpellIds.MAGIC_MISSILE, SpellDiscoverEvent.Source.CASTING);
                t.check(data.receivedJournal() && data.isAwakened(), "completed intro again");
                t.check(
                    mage.entity()
                        .func_147099_x()
                        .writeStat(SpellDiscovery.AWAKENING) == 1,
                    "award restored");
            })
            .succeed();
    }

    @GameTest(description = "Resetting with empty hands does not call a crow for a stowed crystal", timeout = 390)
    public static void emptyHandReset(TestContext t) {
        TestPlayer mage = t.player("Stowed", 0, 0)
            .hold(0, new ItemStack(ModItems.MAGIC_CRYSTAL))
            .hold(1, null);
        new CommandMagic().processCommand(mage.entity(), new String[] { "reset", "intro" });
        t.sequence()
            .waitTicks(190)
            .then(() -> {
                t.check(crow(t) == null, "no visit for an unselected item");
                mage.entity().inventory.currentItem = 0;
            })
            .waitUntil("showing the crystal drew a crow", () -> crow(t) != null, 175)
            .then(() -> t.track(crow(t)))
            .succeed();
    }

    @GameTest(description = "A crow follows its visitor's tossed crystal and takes one from the stack", timeout = 390)
    public static void droppedCrystal(TestContext t) {
        TestPlayer mage = t.player("Toss", 0, 0)
            .hold(0, new ItemStack(ModItems.MAGIC_CRYSTAL, 3, 1));
        // Leave the landing area on the mage's left clear of the guest's pickup radius.
        TestPlayer guest = t.player("Guest", 3, 0);
        PlayerSpellData data = PlayerSpellData.getOrCreate(mage.entity());
        EntityItem[] drops = new EntityItem[2];
        t.sequence()
            .waitUntil("landing", () -> crow(t) != null && crow(t).onGround, 220)
            .then(() -> {
                EntityJournalCrow bird = t.track(crow(t));
                guest.hold(0, new ItemStack(ModItems.MAGIC_CRYSTAL));
                guest.lookAt(bird);
                drops[0] = t.track(
                    guest.entity()
                        .dropOneItem(false));
                drops[0].setPosition(bird.posX, bird.posY + .25, bird.posZ);
                drops[0].motionX = drops[0].motionY = drops[0].motionZ = 0;
            })
            .waitTicks(20)
            .then(() -> {
                t.check(!data.receivedJournal() && !drops[0].isDead, "ignored the bystander's drop");
                mage.lookAt(crow(t));
                mage.face(mage.entity().rotationYaw + 52, 24);
                drops[1] = t.track(
                    mage.entity()
                        .dropOneItem(true));
                t.check(
                    mage.entity()
                        .getHeldItem() == null,
                    "tossed the entire stack");
            })
            .waitUntil("collected the offering", data::receivedJournal, 135)
            .then(() -> {
                EntityJournalCrow bird = crow(t);
                t.check(bird.getDistanceSqToEntity(drops[1]) < 1.5, "reached the crystal before taking it");
                t.check(!drops[1].isDead && drops[1].getEntityItem().stackSize == 2, "left the rest on the ground");
                t.check(
                    bird.getHeldItem().stackSize == 1 && bird.getHeldItem()
                        .getItemDamage() == 1
                        && bird.getHeldItem()
                            .getItem() == ModItems.MAGIC_CRYSTAL,
                    "carried one matching crystal");
                int books = 0;
                for (Object object : t.world().loadedEntityList)
                    if (object instanceof EntityItem drop && drop.getEntityItem()
                        .getItem() == ModItems.ARCANE_JOURNAL && drop.getDistanceSqToEntity(bird) < 4) {
                            t.track(drop);
                            books++;
                        }
                t.check(books == 1, "dropped one journal");
            })
            .succeed();
    }

    @GameTest(description = "Striking the visitor postpones its return for a full Minecraft day", timeout = 710)
    public static void frightened(TestContext t) {
        TestPlayer mage = t.player("Startled", 0, 0)
            .hold(0, new ItemStack(ModItems.MAGIC_CRYSTAL));
        PlayerSpellData data = PlayerSpellData.getOrCreate(mage.entity());
        t.sequence()
            .waitUntil("landed", () -> crow(t) != null && crow(t).onGround, 220)
            .then(() -> {
                mage.attack(t.track(crow(t)));
                NBTTagCompound save = new NBTTagCompound();
                data.saveNBTData(save);
                PlayerSpellData loaded = new PlayerSpellData();
                loaded.loadNBTData(save);
                PlayerSpellData clone = new PlayerSpellData();
                clone.copyDurableFrom(loaded);
                t.check(
                    clone.writeSyncData()
                        .getLong("crowReturnsAt")
                        == t.world()
                            .getTotalWorldTime() + 24000,
                    "the full day's wait survives reload and respawn");
            })
            .waitTicks(290)
            .then(() -> {
                t.check(crow(t) == null && !data.receivedJournal(), "no normal retry after a hit");
                // Move the saved deadline up without changing the world's clock for other tests.
                NBTTagCompound save = new NBTTagCompound();
                data.saveNBTData(save);
                save.getCompoundTag("UralteZauberPlayer")
                    .setLong(
                        "crowReturnsAt",
                        t.world()
                            .getTotalWorldTime() + 20);
                data.loadNBTData(save);
            })
            .waitUntil("returned when the wait expired", () -> crow(t) != null, 190)
            .then(() -> t.track(crow(t)))
            .succeed();
    }

    @GameTest(description = "A missed exchange leaves another chance to meet the crow", timeout = 570)
    public static void returnVisit(TestContext t) {
        TestPlayer mage = t.player("Another", 0, 0)
            .hold(0, new ItemStack(ModItems.MAGIC_CRYSTAL));
        t.sequence()
            .waitUntil("visitor", () -> crow(t) != null, 175)
            .then(() -> {
                t.track(crow(t));
                mage.hold(0, null);
            })
            .waitUntil("left without payment", () -> crow(t) == null, 145)
            .then(() -> { mage.hold(0, new ItemStack(ModItems.MAGIC_CRYSTAL)); })
            .waitUntil("another visit", () -> crow(t) != null, 245)
            .then(() -> t.track(crow(t)))
            .succeed();
    }
}
