package industries.angelic.uraltezauber.gametest;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.util.MathHelper;

import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.api.spell.event.SpellDiscoverEvent;
import industries.angelic.uraltezauber.api.wand.WandData;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.common.block.ModBlocks;
import industries.angelic.uraltezauber.common.compat.hand.CastingHand;
import industries.angelic.uraltezauber.common.gui.JournalContainer;
import industries.angelic.uraltezauber.common.gui.LecternContainer;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.magic.ChanneledCasting;
import industries.angelic.uraltezauber.common.magic.MagicStats;
import industries.angelic.uraltezauber.common.player.GuideEntry;
import industries.angelic.uraltezauber.common.player.PlayerSpellData;
import industries.angelic.uraltezauber.common.player.SpellDiscovery;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.common.tile.TileEntityLectern;
import industries.angelic.uraltezauber.common.wand.WandMaterial;
import industries.angelic.uraltezauber.common.wand.WandParts;
import industries.angelic.uraltezauber.config.MagicConfig;
import industries.angelic.uraltezauber.config.MagicKnobsConfig;

public final class LecternGameTests {

    private LecternGameTests() {}

    private static TileEntityLectern place(TestContext t) {
        t.setBlock(0, 0, 0, ModBlocks.LECTERN);
        return (TileEntityLectern) t.world()
            .getTileEntity(
                MathHelper.floor_double(t.x(0)),
                MathHelper.floor_double(t.y(0)),
                MathHelper.floor_double(t.z(0)));
    }

    private static void use(TestContext t, TestPlayer mage, TileEntityLectern tile) {
        mage.lookAt(t.x(0), t.y(.8), t.z(0));
        t.check(
            ModBlocks.LECTERN
                .onBlockActivated(t.world(), tile.xCoord, tile.yCoord, tile.zCoord, mage.entity(), 1, .5F, 1, .5F),
            "lectern consumed the interaction");
    }

    @GameTest(
        description = "Only an uninterrupted hold binds the selected slot, without consuming or learning the book")
    public static void bind(TestContext t) {
        TileEntityLectern tile = place(t);
        ItemStack book = ModItems.SPELL_BOOK.createStack(SpellIds.FIREBALL);
        TestPlayer mage = t.player("Reader", 0, 2)
            .hold(0, book.copy());
        WandParts parts = new WandParts(SpellElement.MAGIC, WandMaterial.CRYSTAL, WandMaterial.OAK, WandMaterial.IRON);
        ItemStack wand = parts.fused();
        WandItem item = (WandItem) wand.getItem();
        int count = item.getSpellSlotCount(wand), capacity = item.getManaCapacity(wand);
        WandData.setSpell(wand, capacity, count, 0, SpellIds.HEAL);
        WandData.setSpell(wand, capacity, count, 1, SpellIds.LIGHT);
        WandData.selectSpell(wand, capacity, count, 1);
        use(t, mage, tile);
        t.check(
            mage.entity()
                .getHeldItem() == null && ItemStack.areItemStacksEqual(book, tile.getStack()),
            "book placed");
        mage.hold(0, wand);
        use(t, mage, tile);
        t.sequence()
            .waitTicks(8)
            .then(() -> {
                t.check(
                    mage.entity()
                        .isUsingItem(),
                    "holding the wand");
                mage.entity()
                    .stopUsingItem();
            })
            .waitTicks(TileEntityLectern.BIND_TICKS)
            .then(() -> {
                t.check(SpellIds.LIGHT.equals(WandData.getSelectedSpell(wand, count)), "release cancelled");
                use(t, mage, tile);
            })
            .waitTicks(6)
            .then(() -> WandData.selectSpell(wand, capacity, count, 0))
            .waitTicks(TileEntityLectern.BIND_TICKS)
            .then(() -> {
                t.check(SpellIds.HEAL.equals(WandData.getSelectedSpell(wand, count)), "slot change cancelled");
                WandData.selectSpell(wand, capacity, count, 1);
                use(t, mage, tile);
            })
            .waitTicks(TileEntityLectern.BIND_TICKS + 2)
            .then(() -> {
                t.check(SpellIds.FIREBALL.equals(WandData.getSelectedSpell(wand, count)), "selected spell replaced");
                t.check(parts.equals(WandParts.read(wand)), "binding kept the core and iron pommel");
                t.check(
                    SpellIds.HEAL.equals(
                        WandData.getSpells(wand, count)
                            .get(0)),
                    "first slot untouched");
                t.check(ItemStack.areItemStacksEqual(book, tile.getStack()), "book retained");
                t.check(
                    !PlayerSpellData.getOrCreate(mage.entity())
                        .isDiscovered(SpellIds.FIREBALL),
                    "binding did not discover");
                t.check(
                    !mage.entity()
                        .isUsingItem(),
                    "wand released");
                mage.hold(0, null);
                mage.entity()
                    .setSneaking(true);
                use(t, mage, tile);
                t.check(!tile.hasBook() && mage.entity().inventory.hasItem(ModItems.SPELL_BOOK), "retrieved book");
            })
            .succeed();
    }

    @GameTest(description = "A refused binding spends a little mana and stamina only when the wand hisses")
    public static void refuse(TestContext t) {
        double pressure = MagicConfig.pressurePerWeight;
        MagicConfig.pressurePerWeight = 0;
        t.cleanup(() -> MagicConfig.pressurePerWeight = pressure);
        TileEntityLectern tile = place(t);
        ItemStack book = ModItems.SPELL_BOOK.createStack(SpellIds.BLINK);
        tile.setStack(book);
        ItemStack wand = WandParts.starter(SpellElement.MAGIC)
            .fused();
        WandItem item = (WandItem) wand.getItem();
        int slots = item.getSpellSlotCount(wand);
        WandData.setSpell(wand, item.getManaCapacity(wand), slots, 0, SpellIds.HEAL);
        TestPlayer mage = t.player("Reader", 0, 2)
            .hold(0, wand);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        stats.reset();
        stats.setOutflux(100);
        double mana = stats.getReserve(), stamina = stats.getStamina();
        PlayerSpellData data = PlayerSpellData.getOrCreate(mage.entity());
        // Blink would burn up this wand on a cast.
        use(t, mage, tile);
        t.sequence()
            .waitTicks(13)
            .then(
                () -> mage.entity()
                    .stopUsingItem())
            .waitTicks(10)
            .then(() -> {
                t.check(!data.hasGuideEntry(GuideEntry.WAND_LIMIT), "no note on an interrupted binding");
                t.checkNear(mana, stats.getReserve(), "release before the hiss costs no mana");
                t.checkNear(stamina, stats.getStamina(), "release before the hiss costs no stamina");
                use(t, mage, tile);
            })
            .waitTicks(14)
            .then(
                () -> t.check(
                    tile.isBinding(mage.entity()) && mage.entity()
                        .isUsingItem(),
                    "binding started"))
            .waitTicks(9)
            .then(() -> {
                t.check(
                    !tile.busy() && !mage.entity()
                        .isUsingItem(),
                    "let go before a full bind");
                t.check(
                    mage.entity()
                        .getHeldItem() == wand
                        && !mage.entity()
                            .isBurning(),
                    "no combustion");
                t.check(SpellIds.HEAL.equals(WandData.getSelectedSpell(wand, slots)), "previous spell retained");
                t.check(ItemStack.areItemStacksEqual(tile.getStack(), book), "book unchanged");
                t.check(!data.isDiscovered(SpellIds.BLINK), "no discovery");
                t.check(data.unread(GuideEntry.WAND_LIMIT), "first refusal leaves a starred observation");
                PlayerSpellData synced = new PlayerSpellData();
                synced.readSyncData(data.writeSyncData(), SpellDataManager.current());
                t.check(synced.unread(GuideEntry.WAND_LIMIT), "the reader sees the star");
                data.readGuideEntry(GuideEntry.WAND_LIMIT);
                t.checkNear(mana - 2, stats.getReserve(), "one refusal charge");
                t.checkNear(stamina - 2 * MagicKnobsConfig.staminaCost, stats.getStamina(), "one stamina charge");
                stats.setReserve(1);
                stats.setStamina(.5);
                use(t, mage, tile);
            })
            .waitTicks(23)
            .then(() -> {
                t.check(
                    data.hasGuideEntry(GuideEntry.WAND_LIMIT) && !data.unread(GuideEntry.WAND_LIMIT),
                    "another refusal leaves the note read");
                t.checkNear(0, stats.getReserve(), "only remaining mana taken");
                t.checkNear(0, stats.getStamina(), "only remaining stamina taken");
                t.checkNear(
                    mage.entity()
                        .getMaxHealth(),
                    mage.entity()
                        .getHealth(),
                    "no health cost");
                ItemStack stronger = new ItemStack(ModItems.APPRENTICE_WAND);
                mage.hold(0, stronger);
                stats.setOutflux(1);
                stats.setReserve(0);
                use(t, mage, tile);
            })
            .waitTicks(TileEntityLectern.BIND_TICKS + 2)
            .then(() -> {
                ItemStack stronger = mage.entity()
                    .getHeldItem();
                t.check(
                    SpellIds.BLINK.equals(
                        WandData
                            .getSelectedSpell(stronger, ((WandItem) stronger.getItem()).getSpellSlotCount(stronger))),
                    "only the wand needs to be ready");
            })
            .succeed();
    }

    @GameTest(description = "The player can follow a rising book with an empty wand slot and cannot bind it twice")
    public static void follow(TestContext t) {
        TileEntityLectern tile = place(t);
        // Same tier as the starter. This combination conducts exactly Fireball's minimum of 16 mana per tick.
        ItemStack wand = new WandParts(SpellElement.MAGIC, WandMaterial.SHARD, WandMaterial.BLAZE, WandMaterial.COPPER)
            .fused();
        int count = ((WandItem) wand.getItem()).getSpellSlotCount(wand);
        TestPlayer mage = t.player("Follower", 0, 2)
            .hold(0, wand);
        tile.setStack(ModItems.SPELL_BOOK.createStack(SpellIds.FIREBALL));
        use(t, mage, tile);
        t.sequence()
            .waitTicks(14)
            .then(() -> {
                mage.lookAt(t.x(0), t.y(1.36), t.z(0));
                t.check(tile.lookingAtBook(mage.entity()), "raised book is still in sight");
            })
            .waitTicks(TileEntityLectern.BIND_TICKS - 12)
            .then(() -> {
                t.check(SpellIds.FIREBALL.equals(WandData.getSelectedSpell(wand, count)), "bound from the raised book");
                use(t, mage, tile);
                t.check(
                    !tile.busy() && !mage.entity()
                        .isUsingItem(),
                    "no second binding for the same spell");
            })
            .succeed();
    }

    @GameTest(
        description = "Only successful uses enter the journal, including already identified spells and Light Bolt")
    public static void journal(TestContext t) {
        double misfires = MagicKnobsConfig.misfires;
        MagicKnobsConfig.misfires = 0;
        t.cleanup(() -> MagicKnobsConfig.misfires = misfires);
        ItemStack wand = new ItemStack(ModItems.NOVICE_WAND);
        WandItem item = (WandItem) wand.getItem();
        int count = item.getSpellSlotCount(wand), capacity = item.getManaCapacity(wand);
        WandData.setSpell(wand, capacity, count, 0, SpellIds.HEAL);
        WandData.setSpell(wand, capacity, count, 1, SpellIds.MAGIC_MISSILE);
        TestPlayer mage = t.player("Journal", 0, 0)
            .list()
            .hold(0, wand);
        PlayerSpellData data = PlayerSpellData.getOrCreate(mage.entity());
        data.discover(SpellIds.HEAL);
        MagicStats.getOrCreate(mage.entity())
            .reset();
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                t.check(
                    data.getJournalSpells()
                        .isEmpty(),
                    "identification alone did not add a spell");
                ChanneledCasting
                    .request(mage.entity(), CastingHand.MAIN_HAND, SpellIds.HEAL, 0, ChanneledCasting.Action.TAP);
                t.check(
                    data.getJournalSpells()
                        .isEmpty(),
                    "healing at full health added nothing");
                t.check(!data.isAwakened(), "identification and a failed cast do not awaken");
                mage.health(10);
            })
            .waitTicks(22)
            .then(() -> {
                ChanneledCasting
                    .request(mage.entity(), CastingHand.MAIN_HAND, SpellIds.HEAL, 0, ChanneledCasting.Action.TAP);
                t.check(
                    data.getJournalSpells()
                        .contains(SpellIds.HEAL),
                    "successful healing added Heal");
                t.check(data.isAwakened(), "first successful cast awakened the player");
                t.check(!data.hasGuideEntry(GuideEntry.CASTING), "Heal did not unlock the Light Bolt page");
                t.check(data.unread(GuideEntry.CRYSTALS), "any first cast reveals Drawing Mana");
                t.check(
                    mage.entity()
                        .func_147099_x()
                        .hasAchievementUnlocked(SpellDiscovery.AWAKENING),
                    "achievement earned");
                WandData.selectSpell(wand, capacity, count, 1);
            })
            .waitTicks(22)
            .then(() -> {
                ChanneledCasting.request(
                    mage.entity(),
                    CastingHand.MAIN_HAND,
                    SpellIds.MAGIC_MISSILE,
                    0,
                    ChanneledCasting.Action.TAP);
                t.check(
                    data.getJournalSpells()
                        .contains(SpellIds.MAGIC_MISSILE),
                    "first Light Bolt added despite implicit discovery");
                data.recordGrowth(
                    12,
                    java.util.Collections.singletonList(new net.minecraft.util.ChatComponentText("Reserve 100 → 102")));
                PlayerSpellData synced = new PlayerSpellData();
                synced.readSyncData(data.writeSyncData(), SpellDataManager.current());
                t.check(
                    synced.getJournalSpells()
                        .equals(data.getJournalSpells()),
                    "both entries synced");
                PlayerSpellData clone = new PlayerSpellData();
                clone.copyDurableFrom(synced);
                t.check(clone.isAwakened(), "awakening survives sync and replacement");
                t.check(clone.unread(GuideEntry.CASTING), "Light Bolt unlocked an unread guide page");
                t.check(
                    mage.entity()
                        .func_147099_x()
                        .writeStat(SpellDiscovery.AWAKENING) == 1,
                    "only one awakening");
                t.check(
                    clone.growthLog()
                        .getCompoundTagAt(0)
                        .getLong("day") == 12,
                    "growth log survived sync and replacement");
                t.check(
                    clone.getJournalSpells()
                        .equals(data.getJournalSpells()),
                    "journal survived replacement");
            })
            .succeed();
    }

    @GameTest(description = "Guide pages, bookmarks and unread stars follow the reader on a shared lectern")
    public static void guide(TestContext t) {
        TileEntityLectern tile = place(t);
        TestPlayer mage = t.player("Apprentice", 0, 2)
            .hold(0, new ItemStack(ModItems.ARCANE_JOURNAL));
        PlayerSpellData data = PlayerSpellData.getOrCreate(mage.entity());
        int wand = JournalContainer.guideButton(GuideEntry.WAND);
        int casting = JournalContainer.guideButton(GuideEntry.CASTING);
        int lectern = JournalContainer.guideButton(GuideEntry.LECTERN);
        int crystals = JournalContainer.guideButton(GuideEntry.CRYSTALS);
        int fusion = JournalContainer.guideButton(GuideEntry.FUSION);
        JournalContainer held = JournalContainer.at(mage.entity(), t.world(), 0, -1, 0);
        t.check(
            held.enchantItem(mage.entity(), JournalContainer.GUIDE) && data.unread(GuideEntry.WAND),
            "opening the list leaves the wand unread");
        SpellDiscovery.discover(mage.entity(), SpellIds.MAGIC_MISSILE, SpellDiscoverEvent.Source.COMMAND);
        t.check(
            !held.enchantItem(mage.entity(), casting) && !held.enchantItem(mage.entity(), lectern)
                && !held.enchantItem(mage.entity(), crystals)
                && !held.enchantItem(mage.entity(), fusion),
            "identification cannot open locked pages");
        t.check(held.enchantItem(mage.entity(), wand) && !data.hasUnreadGuide(), "reading clears the star");
        use(t, mage, tile);
        JournalContainer placed = JournalContainer.at(mage.entity(), t.world(), tile.xCoord, tile.yCoord, tile.zCoord);
        t.check(placed.guide(mage.entity()) == GuideEntry.WAND, "wand bookmark survived placement");
        SpellDiscovery.discover(mage.entity(), SpellIds.MAGIC_MISSILE, SpellDiscoverEvent.Source.CASTING);
        t.check(
            data.unread(GuideEntry.CASTING) && data.unread(GuideEntry.LECTERN)
                && data.unread(GuideEntry.CRYSTALS)
                && !data.unread(GuideEntry.WAND),
            "only the new pages glint");
        t.check(
            placed.enchantItem(mage.entity(), crystals) && !data.unread(GuideEntry.CRYSTALS),
            "reading Drawing Mana clears its star");
        t.check(
            data.unread(GuideEntry.FUSION) && placed.enchantItem(mage.entity(), fusion)
                && !data.unread(GuideEntry.FUSION),
            "the first cast also reveals wand fusion");
        t.check(
            placed.enchantItem(mage.entity(), casting) && tile.journalSpell(mage.entity()) == null,
            "a guide page cannot be bound to a wand");
        t.check(data.unread(GuideEntry.LECTERN) && !data.unread(GuideEntry.CASTING), "the link is still unread");
        t.check(
            placed.enchantItem(mage.entity(), lectern) && placed.guide(mage.entity()) == GuideEntry.LECTERN
                && tile.journalSpell(mage.entity()) == null
                && !data.hasUnreadGuide(),
            "opened the linked lectern page");
        TestPlayer guest = t.player("Reader", 2, 0);
        t.check(
            placed.guide(guest.entity()) == null && PlayerSpellData.getOrCreate(guest.entity())
                .unread(GuideEntry.WAND),
            "the guest keeps their own pages and stars");
        SpellDiscovery.discover(mage.entity(), SpellIds.MAGIC_MISSILE, SpellDiscoverEvent.Source.CASTING);
        NBTTagCompound saved = new NBTTagCompound();
        data.saveNBTData(saved);
        PlayerSpellData loaded = new PlayerSpellData();
        loaded.loadNBTData(saved);
        t.check(
            loaded.hasGuideEntry(GuideEntry.CASTING) && !loaded.hasUnreadGuide(),
            "read state survives recasting and reload");
        NBTTagCompound legacy = data.writeSyncData();
        legacy.getCompoundTag("guide")
            .removeTag(GuideEntry.CRYSTALS.key);
        legacy.getCompoundTag("guide")
            .removeTag(GuideEntry.FUSION.key);
        legacy.getCompoundTag("guide")
            .removeTag(GuideEntry.LECTERN.key);
        loaded.readSyncData(legacy, SpellDataManager.current());
        t.check(
            !loaded.unread(GuideEntry.CASTING) && loaded.unread(GuideEntry.LECTERN)
                && loaded.unread(GuideEntry.CRYSTALS)
                && loaded.unread(GuideEntry.FUSION),
            "a previously read Casting page gains an unread Lectern link");
        legacy.removeTag("guide");
        loaded.readSyncData(legacy, SpellDataManager.current());
        t.check(
            loaded.unread(GuideEntry.CASTING) && loaded.unread(GuideEntry.LECTERN),
            "older journals unlock both pages from a previous Light Bolt");
        data.resetIntroduction();
        loaded.readSyncData(data.writeSyncData(), SpellDataManager.current());
        t.check(
            !loaded.hasGuideEntry(GuideEntry.CASTING) && !loaded.hasGuideEntry(GuideEntry.LECTERN)
                && !loaded.hasGuideEntry(GuideEntry.CRYSTALS)
                && !loaded.hasGuideEntry(GuideEntry.FUSION)
                && loaded.unread(GuideEntry.WAND),
            "intro reset restored the first page");
        SpellDiscovery.discover(mage.entity(), SpellIds.MAGIC_MISSILE, SpellDiscoverEvent.Source.CASTING);
        t.check(data.unread(GuideEntry.CASTING), "a previously journalled cast unlocks the page again");
        t.sequence()
            .succeed();
    }

    private static boolean select(JournalContainer reading, TestPlayer mage, net.minecraft.util.ResourceLocation id) {
        int button = reading.button(id);
        if (button >= 128) reading.enchantItem(mage.entity(), (byte) (128 | (button >> 7)));
        return reading.enchantItem(mage.entity(), button & 127);
    }

    @GameTest(
        description = "The bookmarked journal page travels with the book and binds only for a reader who has cast the spell")
    public static void bookmark(TestContext t) {
        TileEntityLectern tile = place(t);
        TestPlayer mage = t.player("Scribe", 0, 2)
            .hold(0, new ItemStack(ModItems.ARCANE_JOURNAL));
        JournalContainer held = JournalContainer.at(mage.entity(), t.world(), 0, -1, 0);
        t.check(!select(held, mage, SpellIds.FIREBALL), "unknown page rejected");
        SpellDiscovery.discover(mage.entity(), SpellIds.FIREBALL, SpellDiscoverEvent.Source.CASTING);
        t.check(select(held, mage, SpellIds.FIREBALL), "select learned spell");
        use(t, mage, tile);
        t.check(!held.canInteractWith(mage.entity()), "held session ended on placement");
        t.check(SpellIds.FIREBALL.equals(tile.journalSpell(mage.entity())), "placed with spell open");
        NBTTagCompound saved = new NBTTagCompound();
        tile.writeToNBT(saved);
        TileEntityLectern loaded = new TileEntityLectern();
        loaded.readFromNBT(saved);
        t.check(SpellIds.FIREBALL.equals(loaded.journalSpell(mage.entity())), "survives reload");
        TestPlayer guest = t.player("Guest", 2, 0);
        ItemStack wand = new ItemStack(ModItems.APPRENTICE_WAND);
        WandItem item = (WandItem) wand.getItem();
        int count = item.getSpellSlotCount(wand), capacity = item.getManaCapacity(wand);
        WandData.setSpell(wand, capacity, count, 0, SpellIds.HEAL);
        WandData.selectSpell(wand, capacity, count, 1);
        mage.hold(0, wand);
        t.check(!tile.canBind(guest.entity(), wand), "another mage cannot borrow knowledge");
        JournalContainer placed = JournalContainer.at(mage.entity(), t.world(), tile.xCoord, tile.yCoord, tile.zCoord);
        t.check(placed.enchantItem(mage.entity(), JournalContainer.SPELLS), "back to spells");
        t.check(tile.journalSpell(mage.entity()) == null && !tile.canBind(mage.entity(), wand), "list is neutral");
        t.check(select(placed, mage, SpellIds.FIREBALL), "preview on the lectern");
        ItemStack weak = WandParts.starter(SpellElement.MAGIC)
            .fused();
        mage.hold(0, weak);
        use(t, mage, tile);
        t.check(tile.isBinding(mage.entity()), "started binding the journal");
        t.check(
            !placed.enchantItem(mage.entity(), JournalContainer.LOG),
            "another reader cannot turn the page mid-bind");
        t.sequence()
            .waitTicks(23)
            .then(() -> {
                t.check(
                    !tile.busy() && SpellIds.FIREBALL.equals(tile.journalSpell(mage.entity())),
                    "refusal keeps the bookmark");
                t.check(
                    !SpellIds.FIREBALL
                        .equals(WandData.getSelectedSpell(weak, ((WandItem) weak.getItem()).getSpellSlotCount(weak))),
                    "journal cannot bypass conductivity");
                mage.hold(0, wand);
                use(t, mage, tile);
            })
            .waitTicks(TileEntityLectern.BIND_TICKS + 2)
            .then(() -> {
                t.check(
                    SpellIds.FIREBALL.equals(WandData.getSelectedSpell(wand, count)),
                    "journal bound selected spell");
                t.check(
                    SpellIds.HEAL.equals(
                        WandData.getSpells(wand, count)
                            .get(0)),
                    "previous slot preserved");
                t.check(
                    tile.hasJournal() && SpellIds.FIREBALL.equals(tile.journalSpell(mage.entity())),
                    "journal stayed open");
                use(t, mage, tile);
                t.check(
                    !tile.busy() && !mage.entity()
                        .isUsingItem(),
                    "matching wand reads instead of rebinding");
                t.check(mage.entity().openContainer instanceof JournalContainer, "matching wand reopened the journal");
                mage.entity()
                    .closeScreen();
                t.check(
                    placed.enchantItem(mage.entity(), JournalContainer.LOG) && tile.journalSpell(mage.entity()) == null,
                    "switching tabs ends the preview");
            })
            .succeed();
    }

    @GameTest(description = "Looking away cancels the ritual. A neutral journal page opens for reading")
    public static void exchange(TestContext t) {
        TileEntityLectern tile = place(t);
        TestPlayer mage = t.player("Exchange", 0, 2);
        ItemStack wand = new ItemStack(ModItems.NOVICE_WAND);
        WandItem item = (WandItem) wand.getItem();
        int count = item.getSpellSlotCount(wand);
        WandData.setSpell(wand, item.getManaCapacity(wand), count, 0, SpellIds.HEAL);
        tile.setStack(ModItems.SPELL_BOOK.createStack(SpellIds.LIGHT));
        mage.hold(0, wand);
        use(t, mage, tile);
        t.sequence()
            .waitTicks(8)
            .then(() -> mage.lookAt(t.x(5), t.y(1), t.z(2)))
            .waitTicks(TileEntityLectern.BIND_TICKS)
            .then(() -> {
                t.check(
                    !mage.entity()
                        .isUsingItem(),
                    "looking away stopped the ritual");
                t.check(SpellIds.HEAL.equals(WandData.getSelectedSpell(wand, count)), "spell unchanged");
                tile.takeBook(mage.entity());
                mage.hold(0, new ItemStack(ModItems.ARCANE_JOURNAL));
                use(t, mage, tile);
                t.check(tile.hasJournal(), "journal placed");
                mage.hold(0, wand);
                use(t, mage, tile);
                t.check(
                    !mage.entity()
                        .isUsingItem(),
                    "neutral page does not bind");
                t.check(mage.entity().openContainer instanceof JournalContainer, "wand opened the journal");
                mage.entity()
                    .closeScreen();
                t.check(tile.hasJournal(), "journal stays on the lectern");
            })
            .succeed();
    }

    @GameTest(description = "A sword or any other item but a wand in hand still opens the journal for reading")
    public static void readWithASword(TestContext t) {
        TileEntityLectern tile = place(t);
        TestPlayer mage = t.player("Swordsman", 0, 2);
        mage.hold(0, new ItemStack(ModItems.ARCANE_JOURNAL));
        use(t, mage, tile);
        t.check(tile.hasJournal(), "journal placed");
        mage.hold(0, new ItemStack(Items.iron_sword));
        use(t, mage, tile);
        t.check(mage.entity().openContainer instanceof JournalContainer, "sword in hand opened the journal");
        mage.entity()
            .closeScreen();
        t.check(tile.hasJournal(), "journal stays on the lectern");
        t.check(
            mage.entity()
                .getHeldItem() != null
                && mage.entity()
                    .getHeldItem()
                    .getItem() == Items.iron_sword,
            "sword stays in hand");
        t.sequence()
            .succeed();
    }

    @GameTest(description = "Vanilla book pages persist, pulse redstone and drive the comparator")
    public static void pages(TestContext t) {
        TileEntityLectern tile = place(t);
        ItemStack book = new ItemStack(Items.writable_book);
        NBTTagList pages = new NBTTagList();
        for (String text : new String[] { "one", "two", "three" }) pages.appendTag(new NBTTagString(text));
        book.setTagInfo("pages", pages);
        TestPlayer reader = t.player("Pages", 0, 2)
            .hold(0, book);
        use(t, reader, tile);
        LecternContainer container = LecternContainer.at(t.world(), tile.xCoord, tile.yCoord, tile.zCoord);
        t.check(tile.signal() == 1, "first page");
        t.check(container.enchantItem(reader.entity(), LecternContainer.NEXT), "can turn page");
        t.check(tile.signal() == 8, "middle page");
        t.check(
            ModBlocks.LECTERN.isProvidingWeakPower(t.world(), tile.xCoord, tile.yCoord, tile.zCoord, 1) == 15,
            "pulse");
        NBTTagCompound saved = new NBTTagCompound();
        tile.writeToNBT(saved);
        TileEntityLectern loaded = new TileEntityLectern();
        loaded.readFromNBT(saved);
        t.check(loaded.page() == 1 && loaded.pages() == 3, "page survives reload");
        t.sequence()
            .waitTicks(4)
            .then(() -> {
                t.check(
                    ModBlocks.LECTERN.isProvidingWeakPower(t.world(), tile.xCoord, tile.yCoord, tile.zCoord, 1) == 0,
                    "pulse ended");
                container.enchantItem(reader.entity(), LecternContainer.NEXT);
                t.check(tile.signal() == 15, "last page");
                container.enchantItem(reader.entity(), LecternContainer.TAKE);
                t.check(tile.signal() == 0 && !container.canInteractWith(reader.entity()), "empty");
            })
            .succeed();
    }
}
