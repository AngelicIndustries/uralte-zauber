package industries.angelic.uraltezauber.common.player;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.common.IExtendedEntityProperties;
import net.minecraftforge.common.util.Constants.NBT;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.SpellSnapshot;
import industries.angelic.uraltezauber.api.spell.SpellTier;
import industries.angelic.uraltezauber.api.transportation.TransportationDestination;
import industries.angelic.uraltezauber.common.clairvoyance.ClairvoyanceTarget;
import industries.angelic.uraltezauber.common.entity.EntityJournalCrow;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.config.GameplayConfig;

public final class PlayerSpellData implements IExtendedEntityProperties {

    public static final String IDENTIFIER = UralteZauber.MODID + ":player_data";

    static final String NBT_KEY = "UralteZauberPlayer";
    public static final int DATA_VERSION = 8;
    static final int RECENT_SPELL_LIMIT = 5;
    static final int ALLY_LIMIT = 1024;
    static final int SOULBOUND_TARGET_LIMIT = 1024;
    public static final int TRANSPORTATION_DESTINATION_LIMIT = 4;
    private static final int TRANSPORTATION_DESTINATION_READ_LIMIT = 64;

    private static final int LEGACY_DATA_VERSION = 1;
    private static final int RECENT_SPELL_DATA_VERSION = 2;
    private static final int TRANSPORTATION_DATA_VERSION = 3;
    private static final int SPIRIT_WOLF_DATA_VERSION = 4;
    private static final int CLAIRVOYANCE_DATA_VERSION = 5;
    private static final int SOULBINDING_DATA_VERSION = 6;
    private static final int SPIRIT_HORSE_DATA_VERSION = 7;
    private static final int WORMHOLE_DATA_VERSION = 8;
    private static final String VERSION_KEY = "version";
    private static final String GROWTH_KEY = "journalGrowth";
    private static final int GROWTH_DAYS = 32;
    private static final String JOURNAL_KEY = "journalSpells";
    private static final String DISCOVERED_KEY = "discovered";
    private static final String ALLIES_KEY = "allies";
    private static final String RECENT_KEY = "recent";
    private static final String UUID_MOST_KEY = "most";
    private static final String UUID_LEAST_KEY = "least";
    private static final String ACTIVE_SPELL_KEY = "activeSpell";
    private static final String ACTIVE_TICKS_KEY = "activeTicks";
    private static final String SCROLL_COOLDOWN_KEY = "scrollCooldown";
    private static final String HIGHEST_TIER_KEY = "highestTier";
    private static final String RECENT_SPELL_KEY = "spell";
    private static final String RECENT_TIME_KEY = "time";
    private static final String TRANSPORTATION_DESTINATIONS_KEY = "transportationDestinations";
    private static final String DESTINATION_DIMENSION_KEY = "dimension";
    private static final String DESTINATION_X_KEY = "x";
    private static final String DESTINATION_Y_KEY = "y";
    private static final String DESTINATION_Z_KEY = "z";
    private static final String ACTIVE_SPIRIT_WOLF_KEY = "activeSpiritWolf";
    private static final String ACTIVE_SPIRIT_HORSE_KEY = "activeSpiritHorse";
    private static final String CLAIRVOYANCE_TARGET_KEY = "clairvoyanceTarget";
    private static final String SOULBOUND_TARGETS_KEY = "soulboundTargets";
    private static final String WORMHOLE_MARK_KEY = "wormholeMark";
    private static final String ORIENTATION_KEY = "orientation";

    // Absent entries are hidden. A visible entry starts unread and is shared by all the reader's journals.
    private final EnumMap<GuideEntry, Boolean> guide = new EnumMap<>(GuideEntry.class);
    private boolean awakened;
    private boolean receivedJournal;
    private EntityJournalCrow crow;
    private long crowReturnsAt;
    private int visitDelay = 20;
    private int approachSeconds = -1;
    private NBTTagList growthLog = new NBTTagList();
    private final Set<ResourceLocation> journalSpells = new LinkedHashSet<>();
    private final Set<ResourceLocation> discoveredSpells = new LinkedHashSet<>();
    private final Set<UUID> allies = new LinkedHashSet<>();
    private final Deque<RecentSpellCast> recentSpells = new ArrayDeque<>();
    private final Deque<TransportationDestination> transportationDestinations = new ArrayDeque<>();
    private final Set<UUID> soulboundTargets = new LinkedHashSet<>();

    private EntityPlayer player;
    private SpellTier highestTierReached = SpellTier.NOVICE;
    private ResourceLocation activeSpell;
    private int activeTicks;
    private int scrollCooldownTicks;
    private int transportationCountdown;
    private TransportationDestination pendingTransportation;
    private int activeShieldId = -1;
    private UUID activeSpiritWolfId;
    private UUID activeSpiritHorseId;
    private ClairvoyanceTarget clairvoyanceTarget;
    private WormholeMark wormholeMark;

    public static void register(EntityPlayer player) {
        if (get(player) == null) {
            player.registerExtendedProperties(IDENTIFIER, new PlayerSpellData());
        }
    }

    public PlayerSpellData() {
        clearIntroduction();
    }

    public static PlayerSpellData getOrCreate(EntityPlayer player) {
        PlayerSpellData data = get(player);
        if (data == null) {
            data = new PlayerSpellData();
            player.registerExtendedProperties(IDENTIFIER, data);
            data.init(player, player.worldObj);
        }
        return data;
    }

    public static PlayerSpellData get(EntityPlayer player) {
        IExtendedEntityProperties properties = player.getExtendedProperties(IDENTIFIER);
        return properties instanceof PlayerSpellData ? (PlayerSpellData) properties : null;
    }

    @Override
    public void saveNBTData(NBTTagCompound compound) {
        compound.setTag(NBT_KEY, writePersistentData());
    }

    @Override
    public void loadNBTData(NBTTagCompound compound) {
        reset();
        if (!compound.hasKey(NBT_KEY, NBT.TAG_COMPOUND)) {
            return;
        }
        readPersistentData(compound.getCompoundTag(NBT_KEY), SpellDataManager.current());
    }

    @Override
    public void init(Entity entity, World world) {
        if (!(entity instanceof EntityPlayer)) {
            throw new IllegalArgumentException("Player spell data can only be attached to players");
        }
        player = (EntityPlayer) entity;
    }

    public Set<ResourceLocation> getDiscoveredSpells() {
        Set<ResourceLocation> result = new LinkedHashSet<>();
        result.add(SpellIds.MAGIC_MISSILE);
        result.addAll(discoveredSpells);
        return Collections.unmodifiableSet(result);
    }

    public boolean isDiscovered(ResourceLocation spellId) {
        return !SpellIds.NONE.equals(spellId)
            && (SpellIds.MAGIC_MISSILE.equals(spellId) || discoveredSpells.contains(spellId));
    }

    /** Retain the translatable lines from dawn, newest last. Bound the history sent with player data. */
    public void recordGrowth(long day, List<IChatComponent> changes) {
        if (changes.isEmpty()) return;
        NBTTagCompound entry = new NBTTagCompound();
        entry.setLong("day", day);
        NBTTagList lines = new NBTTagList();
        for (IChatComponent change : changes)
            lines.appendTag(new NBTTagString(IChatComponent.Serializer.func_150696_a(change)));
        entry.setTag("lines", lines);
        if (growthLog.tagCount() >= GROWTH_DAYS) growthLog.removeTag(0);
        growthLog.appendTag(entry);
        syncOwner();
    }

    public boolean isAwakened() {
        return awakened;
    }

    boolean awaken() {
        if (awakened) return false;
        awakened = true;
        guide.put(GuideEntry.CRYSTALS, false);
        guide.put(GuideEntry.FUSION, false);
        UralteZauberNetwork.syncPlayerData(player, true);
        return true;
    }

    /** Wait for the player to show the bird a crystal or flower before it approaches. */
    void tickCrow() {
        if ((receivedJournal && crow == null) || --visitDelay > 0) return;
        visitDelay = 20;
        if (crow != null) {
            if (!crow.isDead && crow.worldObj == player.worldObj
                && player.worldObj.getEntityByID(crow.getEntityId()) == crow) return;
            crow = null;
            visitDelay = 200;
            return;
        }
        if (player.worldObj.getTotalWorldTime() < crowReturnsAt) return;
        if (!EntityJournalCrow.holdsOffering(player)) {
            approachSeconds = -1;
            return;
        }
        if (approachSeconds < 0) approachSeconds = 5 + player.getRNG()
            .nextInt(3);
        if (approachSeconds > 0) {
            approachSeconds--;
            return;
        }
        crow = EntityJournalCrow.visit(player);
    }

    void offerToCrow(EntityItem drop) {
        if (crow != null && !crow.isDead) crow.offer(drop);
    }

    public void scareCrow() {
        crowReturnsAt = player.worldObj.getTotalWorldTime() + 24000L;
    }

    public boolean receivedJournal() {
        return receivedJournal;
    }

    public void markJournalReceived() {
        receivedJournal = true;
    }

    /** Replay the visit and first cast without forgetting spells or erasing the growth log. */
    public void resetIntroduction() {
        if (crow != null && !crow.isDead) crow.vanish();
        clearIntroduction();
        syncOwner();
    }

    public NBTTagList growthLog() {
        return (NBTTagList) growthLog.copy();
    }

    /** Spells the player has actually cast, including the initially legible Light Bolt. */
    public Set<ResourceLocation> getJournalSpells() {
        return Collections.unmodifiableSet(journalSpells);
    }

    void addJournalSpell(ResourceLocation spellId) {
        if (!isDiscovered(spellId)) return;
        boolean changed = journalSpells.add(spellId);
        if (SpellIds.MAGIC_MISSILE.equals(spellId) && !guide.containsKey(GuideEntry.CASTING)) {
            guide.put(GuideEntry.CASTING, false);
            guide.put(GuideEntry.LECTERN, false);
            changed = true;
        }
        syncIfChanged(changed);
    }

    public boolean hasGuideEntry(GuideEntry entry) {
        return guide.containsKey(entry);
    }

    public boolean unread(GuideEntry entry) {
        return Boolean.FALSE.equals(guide.get(entry));
    }

    public boolean hasUnreadGuide() {
        return guide.containsValue(false);
    }

    public void noteBindingRefusal() {
        if (guide.putIfAbsent(GuideEntry.WAND_LIMIT, false) == null) syncOwner();
    }

    public void readGuideEntry(GuideEntry entry) {
        if (guide.replace(entry, false, true)) syncOwner();
    }

    public boolean discover(ResourceLocation spellId) {
        requireKnownSpell(spellId);
        if (SpellIds.MAGIC_MISSILE.equals(spellId) || SpellIds.NONE.equals(spellId)) {
            return false;
        }
        boolean changed = discoveredSpells.add(spellId);
        syncIfChanged(changed);
        return changed;
    }

    public boolean forget(ResourceLocation spellId) {
        requireKnownSpell(spellId);
        if (SpellIds.MAGIC_MISSILE.equals(spellId) || SpellIds.NONE.equals(spellId)) {
            return false;
        }
        boolean changed = discoveredSpells.remove(spellId);
        changed |= journalSpells.remove(spellId);
        syncIfChanged(changed);
        return changed;
    }

    public boolean clearDiscoveredSpells() {
        boolean changed = !discoveredSpells.isEmpty() || !journalSpells.isEmpty();
        discoveredSpells.clear();
        journalSpells.clear();
        syncIfChanged(changed);
        return changed;
    }

    public Set<UUID> getAllies() {
        return Collections.unmodifiableSet(allies);
    }

    public boolean isAllied(UUID playerId) {
        return allies.contains(playerId);
    }

    public boolean setAllied(UUID playerId, boolean allied) {
        Objects.requireNonNull(playerId, "playerId");
        boolean changed;
        if (allied) {
            if (allies.size() >= ALLY_LIMIT && !allies.contains(playerId)) {
                throw new IllegalStateException("A player cannot have more than " + ALLY_LIMIT + " allies");
            }
            changed = allies.add(playerId);
        } else {
            changed = allies.remove(playerId);
        }
        syncIfChanged(changed);
        return changed;
    }

    /** Target entities linked to this player's current life by Curse of Soulbinding. */
    public Set<UUID> getSoulboundTargets() {
        return Collections.unmodifiableSet(soulboundTargets);
    }

    public boolean addSoulboundTarget(UUID targetId) {
        Objects.requireNonNull(targetId, "targetId");
        if (soulboundTargets.size() >= SOULBOUND_TARGET_LIMIT && !soulboundTargets.contains(targetId)) {
            return false;
        }
        return soulboundTargets.add(targetId);
    }

    public boolean removeSoulboundTarget(UUID targetId) {
        return soulboundTargets.remove(Objects.requireNonNull(targetId, "targetId"));
    }

    public void clearSoulboundTargets() {
        soulboundTargets.clear();
    }

    public int getScrollCooldown() {
        return scrollCooldownTicks;
    }

    /**
     * Transient cooldown shared by all bound spell scrolls, matching the
     * item-wide vanilla cooldown used by Wizardry 1.12.
     */
    public void setScrollCooldown(int ticks) {
        int replacement = Math.max(0, ticks);
        boolean changed = scrollCooldownTicks != replacement;
        scrollCooldownTicks = replacement;
        syncIfChanged(changed);
    }

    public List<ResourceLocation> getRecentSpells() {
        List<ResourceLocation> result = new ArrayList<>(recentSpells.size());
        for (RecentSpellCast cast : recentSpells) {
            result.add(cast.spellId);
        }
        return Collections.unmodifiableList(result);
    }

    public void recordSuccessfulCast(ResourceLocation spellId) {
        recordSuccessfulCast(spellId, currentWorldTime());
    }

    public void recordSuccessfulCast(ResourceLocation spellId, long worldTime) {
        requireKnownSpell(spellId);
        if (worldTime < 0) {
            throw new IllegalArgumentException("Recent spell timestamp must be non-negative");
        }
        recentSpells.addLast(new RecentSpellCast(spellId, worldTime));
        while (recentSpells.size() > RECENT_SPELL_LIMIT) {
            recentSpells.removeFirst();
        }
        syncOwner();
    }

    public int countRecentCasts(ResourceLocation spellId) {
        return countRecentCasts(spellId, currentWorldTime(), GameplayConfig.recentSpellExpiryTicks);
    }

    public int countRecentCasts(ResourceLocation spellId, long worldTime, int expiryTicks) {
        Objects.requireNonNull(spellId, "spellId");
        if (worldTime < 0 || expiryTicks <= 0) {
            throw new IllegalArgumentException("World time and recent spell expiry must be positive");
        }
        int count = 0;
        for (RecentSpellCast cast : recentSpells) {
            long age = worldTime - cast.worldTime;
            if (cast.spellId.equals(spellId) && age >= 0 && age < expiryTicks) {
                count++;
            }
        }
        return count;
    }

    public SpellTier getHighestTierReached() {
        return highestTierReached;
    }

    public boolean hasReachedTier(SpellTier tier) {
        return Objects.requireNonNull(tier, "tier")
            .ordinal() <= highestTierReached.ordinal();
    }

    public boolean markTierReached(SpellTier tier) {
        Objects.requireNonNull(tier, "tier");
        if (tier.ordinal() <= highestTierReached.ordinal()) {
            return false;
        }
        highestTierReached = tier;
        syncOwner();
        return true;
    }

    public List<TransportationDestination> getTransportationDestinations() {
        return Collections.unmodifiableList(new ArrayList<>(transportationDestinations));
    }

    /**
     * Remembers a destination as the most recent one. Without the
     * transportation charm this is the location used by the spell; a bounded
     * older history may remain for the charm to expose later.
     */
    public boolean setTransportationDestination(TransportationDestination destination) {
        Objects.requireNonNull(destination, "destination");
        List<TransportationDestination> previous = new ArrayList<>(transportationDestinations);
        transportationDestinations.remove(destination);
        if (!transportationDestinations.isEmpty()) {
            transportationDestinations.removeLast();
        }
        transportationDestinations.addLast(destination);
        boolean changed = !previous.equals(new ArrayList<>(transportationDestinations));
        syncIfChanged(changed);
        return changed;
    }

    public boolean hasTransportationDestination(TransportationDestination destination) {
        return transportationDestinations.contains(Objects.requireNonNull(destination, "destination"));
    }

    /**
     * Toggles one Ancient Compass destination.
     *
     * @return the oldest destination evicted by the four-location bound, or
     *         {@code null}
     */
    public TransportationDestination toggleTransportationDestination(TransportationDestination destination) {
        Objects.requireNonNull(destination, "destination");
        if (transportationDestinations.remove(destination)) {
            syncOwner();
            return null;
        }
        transportationDestinations.addLast(destination);
        TransportationDestination evicted = transportationDestinations.size() > TRANSPORTATION_DESTINATION_LIMIT
            ? transportationDestinations.removeFirst()
            : null;
        syncOwner();
        return evicted;
    }

    public boolean markTransportationDestinationUsed(TransportationDestination destination) {
        Objects.requireNonNull(destination, "destination");
        if (!transportationDestinations.remove(destination)) {
            return false;
        }
        transportationDestinations.addLast(destination);
        syncOwner();
        return true;
    }

    /**
     * Returns the one spirit wolf currently assigned to this player, or
     * {@code null}. This is deliberately a single bounded reference rather
     * than a history of summoned entities.
     */
    public UUID getActiveSpiritWolfId() {
        return activeSpiritWolfId;
    }

    public boolean setActiveSpiritWolfId(UUID wolfId) {
        boolean changed = !Objects.equals(activeSpiritWolfId, wolfId);
        activeSpiritWolfId = wolfId;
        syncIfChanged(changed);
        return changed;
    }

    /** Clears the active reference only when it still points at this wolf. */
    public boolean clearActiveSpiritWolfId(UUID wolfId) {
        Objects.requireNonNull(wolfId, "wolfId");
        return Objects.equals(activeSpiritWolfId, wolfId) && setActiveSpiritWolfId(null);
    }

    /** Returns the one spirit horse currently assigned to this player, or {@code null}. */
    public UUID getActiveSpiritHorseId() {
        return activeSpiritHorseId;
    }

    public boolean setActiveSpiritHorseId(UUID horseId) {
        boolean changed = !Objects.equals(activeSpiritHorseId, horseId);
        activeSpiritHorseId = horseId;
        syncIfChanged(changed);
        return changed;
    }

    /** Clears the active reference only when it still points at this horse. */
    public boolean clearActiveSpiritHorseId(UUID horseId) {
        Objects.requireNonNull(horseId, "horseId");
        return Objects.equals(activeSpiritHorseId, horseId) && setActiveSpiritHorseId(null);
    }

    public ClairvoyanceTarget getClairvoyanceTarget() {
        return clairvoyanceTarget;
    }

    public boolean setClairvoyanceTarget(ClairvoyanceTarget target) {
        Objects.requireNonNull(target, "target");
        boolean changed = !target.equals(clairvoyanceTarget);
        clairvoyanceTarget = target;
        syncIfChanged(changed);
        return changed;
    }

    /** The spot Rift Wormhole marked for its next pair of rifts, or null. */
    public WormholeMark getWormholeMark() {
        return wormholeMark;
    }

    /** Marks a spot for Rift Wormhole, or clears the mark with null. */
    public boolean setWormholeMark(WormholeMark mark) {
        boolean changed = !Objects.equals(mark, wormholeMark);
        wormholeMark = mark;
        syncIfChanged(changed);
        return changed;
    }

    public int getTransportationCountdown() {
        return transportationCountdown;
    }

    public void startTransportationCountdown(int ticks) {
        if (ticks <= 0) {
            throw new IllegalArgumentException("Transportation countdown must be positive");
        }
        // The selected circle is last when the cast pays for the trip. Remembering another must not redirect it.
        pendingTransportation = transportationDestinations.peekLast();
        transportationCountdown = ticks;
    }

    public TransportationDestination pendingTransportation() {
        return pendingTransportation;
    }

    /**
     * Advances the transient transportation countdown.
     *
     * @return {@code true} exactly once, when travel should occur
     */
    public boolean tickTransportationCountdown() {
        if (transportationCountdown <= 0) {
            return false;
        }
        boolean ready = transportationCountdown == 1;
        transportationCountdown--;
        if (ready) pendingTransportation = null;
        return ready;
    }

    public ResourceLocation getActiveSpell() {
        return activeSpell;
    }

    public int getActiveTicks() {
        return activeTicks;
    }

    public int getActiveShieldId() {
        return activeShieldId;
    }

    public void setActiveShieldId(int entityId) {
        if (entityId <= 0) {
            throw new IllegalArgumentException("Active shield entity ID must be positive");
        }
        activeShieldId = entityId;
    }

    public void clearActiveShieldId(int entityId) {
        if (activeShieldId == entityId) {
            activeShieldId = -1;
        }
    }

    public void startContinuousCast(ResourceLocation spellId) {
        requireKnownSpell(spellId);
        activeSpell = spellId;
        activeTicks = 0;
        syncOwner();
    }

    public void clearContinuousCast() {
        boolean changed = activeSpell != null || activeTicks != 0;
        clearTransientState();
        syncIfChanged(changed);
    }

    public void tick() {
        if (activeSpell != null && activeTicks < Integer.MAX_VALUE) {
            activeTicks++;
        }
        if (scrollCooldownTicks > 0) {
            scrollCooldownTicks--;
        }
        if (player != null && player.worldObj != null && player.ticksExisted % 60 == 0) {
            pruneExpiredRecentSpells(player.worldObj.getTotalWorldTime(), GameplayConfig.recentSpellExpiryTicks);
        }
    }

    public void copyDurableFrom(PlayerSpellData source) {
        Objects.requireNonNull(source, "source");
        if (source == this) {
            return;
        }
        reset();
        discoveredSpells.addAll(source.discoveredSpells);
        guide.putAll(source.guide);
        awakened = source.awakened;
        receivedJournal = source.receivedJournal;
        crowReturnsAt = source.crowReturnsAt;
        growthLog = source.growthLog();
        journalSpells.addAll(source.journalSpells);
        allies.addAll(source.allies);
        recentSpells.addAll(source.recentSpells);
        transportationDestinations.addAll(source.transportationDestinations);
        highestTierReached = source.highestTierReached;
        activeSpiritWolfId = source.activeSpiritWolfId;
        activeSpiritHorseId = source.activeSpiritHorseId;
        clairvoyanceTarget = source.clairvoyanceTarget;
        wormholeMark = source.wormholeMark;
    }

    /** Copies state which survives a dimension clone but deliberately not a death clone. */
    public void copyDimensionPersistentFrom(PlayerSpellData source) {
        Objects.requireNonNull(source, "source");
        if (source == this) {
            return;
        }
        soulboundTargets.clear();
        soulboundTargets.addAll(source.soulboundTargets);
    }

    NBTTagCompound writePersistentData() {
        NBTTagCompound data = new NBTTagCompound();
        data.setInteger(VERSION_KEY, DATA_VERSION);
        // Keep a fresh player's payload sparse. A reset with an old Light Bolt entry needs an explicit
        // guide so it is distinguishable from a save made before the guide existed.
        if (guide.size() > 1 || !unread(GuideEntry.WAND) || journalSpells.contains(SpellIds.MAGIC_MISSILE)) {
            NBTTagCompound entries = new NBTTagCompound();
            guide.forEach((entry, read) -> entries.setBoolean(entry.key, read));
            data.setTag("guide", entries);
        }
        if (awakened) data.setBoolean("awakened", true);
        if (receivedJournal) data.setBoolean("receivedJournal", true);
        if (crowReturnsAt > 0) data.setLong("crowReturnsAt", crowReturnsAt);
        setTagIfNotEmpty(data, GROWTH_KEY, growthLog());
        setTagIfNotEmpty(data, JOURNAL_KEY, writeSpellList(journalSpells));
        setTagIfNotEmpty(data, DISCOVERED_KEY, writeSpellList(discoveredSpells));
        setTagIfNotEmpty(data, ALLIES_KEY, writeAllies());
        setTagIfNotEmpty(data, RECENT_KEY, writeRecentSpells());
        setTagIfNotEmpty(data, TRANSPORTATION_DESTINATIONS_KEY, writeTransportationDestinations());
        setTagIfNotEmpty(data, SOULBOUND_TARGETS_KEY, writeUuidList(soulboundTargets));
        if (highestTierReached != SpellTier.NOVICE) {
            data.setString(HIGHEST_TIER_KEY, highestTierReached.getSerializedName());
        }
        if (activeSpiritWolfId != null) {
            NBTTagCompound wolf = new NBTTagCompound();
            wolf.setLong(UUID_MOST_KEY, activeSpiritWolfId.getMostSignificantBits());
            wolf.setLong(UUID_LEAST_KEY, activeSpiritWolfId.getLeastSignificantBits());
            data.setTag(ACTIVE_SPIRIT_WOLF_KEY, wolf);
        }
        if (activeSpiritHorseId != null) {
            NBTTagCompound horse = new NBTTagCompound();
            horse.setLong(UUID_MOST_KEY, activeSpiritHorseId.getMostSignificantBits());
            horse.setLong(UUID_LEAST_KEY, activeSpiritHorseId.getLeastSignificantBits());
            data.setTag(ACTIVE_SPIRIT_HORSE_KEY, horse);
        }
        if (clairvoyanceTarget != null) {
            NBTTagCompound target = new NBTTagCompound();
            target.setInteger(DESTINATION_DIMENSION_KEY, clairvoyanceTarget.dimension());
            target.setInteger(DESTINATION_X_KEY, clairvoyanceTarget.x());
            target.setInteger(DESTINATION_Y_KEY, clairvoyanceTarget.y());
            target.setInteger(DESTINATION_Z_KEY, clairvoyanceTarget.z());
            data.setTag(CLAIRVOYANCE_TARGET_KEY, target);
        }
        if (wormholeMark != null) {
            NBTTagCompound mark = new NBTTagCompound();
            mark.setInteger(DESTINATION_DIMENSION_KEY, wormholeMark.dimension());
            mark.setInteger(DESTINATION_X_KEY, wormholeMark.x());
            mark.setInteger(DESTINATION_Y_KEY, wormholeMark.y());
            mark.setInteger(DESTINATION_Z_KEY, wormholeMark.z());
            mark.setInteger(ORIENTATION_KEY, wormholeMark.orientation());
            data.setTag(WORMHOLE_MARK_KEY, mark);
        }
        return data;
    }

    public NBTTagCompound writeSyncData() {
        NBTTagCompound data = writePersistentData();
        // The link set is server-authoritative and can be large; clients never
        // use it, so keep it out of routine player-data synchronization.
        data.removeTag(SOULBOUND_TARGETS_KEY);
        if (activeSpell != null) {
            data.setString(ACTIVE_SPELL_KEY, activeSpell.toString());
            data.setInteger(ACTIVE_TICKS_KEY, activeTicks);
        }
        if (scrollCooldownTicks > 0) {
            data.setInteger(SCROLL_COOLDOWN_KEY, scrollCooldownTicks);
        }
        return data;
    }

    void readPersistentData(NBTTagCompound data, SpellSnapshot spells) {
        reset();
        int version = data.getInteger(VERSION_KEY);
        if (version < LEGACY_DATA_VERSION || version > DATA_VERSION) {
            UralteZauber.LOG.warn("Ignoring unsupported player spell data version {}", version);
            return;
        }

        awakened = data.getBoolean("awakened");
        receivedJournal = data.getBoolean("receivedJournal");
        crowReturnsAt = data.getLong("crowReturnsAt");
        NBTTagList days = data.getTagList(GROWTH_KEY, NBT.TAG_COMPOUND);
        for (int i = Math.max(0, days.tagCount() - GROWTH_DAYS); i < days.tagCount(); i++) {
            growthLog.appendTag(
                days.getCompoundTagAt(i)
                    .copy());
        }
        readSpellSet(data.getTagList(DISCOVERED_KEY, NBT.TAG_STRING), spells, discoveredSpells);
        discoveredSpells.remove(SpellIds.MAGIC_MISSILE);
        readSpellSet(data.getTagList(JOURNAL_KEY, NBT.TAG_STRING), spells, journalSpells);
        journalSpells.removeIf(id -> !isDiscovered(id));
        if (data.hasKey("guide", NBT.TAG_COMPOUND)) {
            NBTTagCompound entries = data.getCompoundTag("guide");
            for (GuideEntry entry : GuideEntry.values()) {
                if (entries.hasKey(entry.key, NBT.TAG_BYTE)) guide.put(entry, entries.getBoolean(entry.key));
            }
        } else if (journalSpells.contains(SpellIds.MAGIC_MISSILE)) {
            // Older journals already record successful casts.
            guide.put(GuideEntry.CASTING, false);
        }
        if (hasGuideEntry(GuideEntry.CASTING)) guide.putIfAbsent(GuideEntry.LECTERN, false);
        if (awakened || hasGuideEntry(GuideEntry.CASTING)) {
            guide.putIfAbsent(GuideEntry.CRYSTALS, false);
            guide.putIfAbsent(GuideEntry.FUSION, false);
        }
        readAllies(data.getTagList(ALLIES_KEY, NBT.TAG_COMPOUND));
        if (version >= RECENT_SPELL_DATA_VERSION) {
            readRecent(data.getTagList(RECENT_KEY, NBT.TAG_COMPOUND), spells);
            highestTierReached = readTier(data.getString(HIGHEST_TIER_KEY));
        }
        if (version >= TRANSPORTATION_DATA_VERSION) {
            readTransportationDestinations(data.getTagList(TRANSPORTATION_DESTINATIONS_KEY, NBT.TAG_COMPOUND));
        }
        if (version >= SPIRIT_WOLF_DATA_VERSION && data.hasKey(ACTIVE_SPIRIT_WOLF_KEY, NBT.TAG_COMPOUND)) {
            NBTTagCompound wolf = data.getCompoundTag(ACTIVE_SPIRIT_WOLF_KEY);
            UUID wolfId = new UUID(wolf.getLong(UUID_MOST_KEY), wolf.getLong(UUID_LEAST_KEY));
            if (wolfId.getMostSignificantBits() != 0 || wolfId.getLeastSignificantBits() != 0) {
                activeSpiritWolfId = wolfId;
            }
        }
        if (version >= SPIRIT_HORSE_DATA_VERSION && data.hasKey(ACTIVE_SPIRIT_HORSE_KEY, NBT.TAG_COMPOUND)) {
            NBTTagCompound horse = data.getCompoundTag(ACTIVE_SPIRIT_HORSE_KEY);
            UUID horseId = new UUID(horse.getLong(UUID_MOST_KEY), horse.getLong(UUID_LEAST_KEY));
            if (horseId.getMostSignificantBits() != 0 || horseId.getLeastSignificantBits() != 0) {
                activeSpiritHorseId = horseId;
            }
        }
        if (version >= CLAIRVOYANCE_DATA_VERSION && data.hasKey(CLAIRVOYANCE_TARGET_KEY, NBT.TAG_COMPOUND)) {
            NBTTagCompound target = data.getCompoundTag(CLAIRVOYANCE_TARGET_KEY);
            int x = target.getInteger(DESTINATION_X_KEY);
            int y = target.getInteger(DESTINATION_Y_KEY);
            int z = target.getInteger(DESTINATION_Z_KEY);
            if (ClairvoyanceTarget.isValid(x, y, z)) {
                clairvoyanceTarget = new ClairvoyanceTarget(target.getInteger(DESTINATION_DIMENSION_KEY), x, y, z);
            }
        }
        if (version >= SOULBINDING_DATA_VERSION) {
            readUuidSet(
                data.getTagList(SOULBOUND_TARGETS_KEY, NBT.TAG_COMPOUND),
                soulboundTargets,
                SOULBOUND_TARGET_LIMIT);
        }
        if (version >= WORMHOLE_DATA_VERSION && data.hasKey(WORMHOLE_MARK_KEY, NBT.TAG_COMPOUND)) {
            NBTTagCompound mark = data.getCompoundTag(WORMHOLE_MARK_KEY);
            wormholeMark = new WormholeMark(
                mark.getInteger(DESTINATION_DIMENSION_KEY),
                mark.getInteger(DESTINATION_X_KEY),
                mark.getInteger(DESTINATION_Y_KEY),
                mark.getInteger(DESTINATION_Z_KEY),
                mark.getInteger(ORIENTATION_KEY) & 3);
        }
    }

    public void readSyncData(NBTTagCompound data, SpellSnapshot spells) {
        readPersistentData(data, spells);
        soulboundTargets.clear();
        ResourceLocation syncedActiveSpell = readKnownSpell(data.getString(ACTIVE_SPELL_KEY), spells);
        if (syncedActiveSpell != null) {
            activeSpell = syncedActiveSpell;
            activeTicks = Math.max(0, data.getInteger(ACTIVE_TICKS_KEY));
        }
        scrollCooldownTicks = Math.max(0, data.getInteger(SCROLL_COOLDOWN_KEY));
    }

    private void clearIntroduction() {
        guide.clear();
        guide.put(GuideEntry.WAND, false);
        awakened = receivedJournal = false;
        crowReturnsAt = 0;
        crow = null;
        visitDelay = 20;
        approachSeconds = -1;
    }

    private void reset() {
        clearIntroduction();
        growthLog = new NBTTagList();
        discoveredSpells.clear();
        journalSpells.clear();
        allies.clear();
        recentSpells.clear();
        transportationDestinations.clear();
        soulboundTargets.clear();
        highestTierReached = SpellTier.NOVICE;
        activeSpell = null;
        activeTicks = 0;
        scrollCooldownTicks = 0;
        transportationCountdown = 0;
        pendingTransportation = null;
        activeShieldId = -1;
        activeSpiritWolfId = null;
        activeSpiritHorseId = null;
        clairvoyanceTarget = null;
        wormholeMark = null;
    }

    void clearTransientState() {
        activeSpell = null;
        activeTicks = 0;
        activeShieldId = -1;
    }

    private void requireKnownSpell(ResourceLocation spellId) {
        SpellDataManager.current()
            .require(Objects.requireNonNull(spellId, "spellId"));
    }

    private void syncIfChanged(boolean changed) {
        if (changed) {
            syncOwner();
        }
    }

    private void syncOwner() {
        if (player != null && player.worldObj != null && !player.worldObj.isRemote) {
            UralteZauberNetwork.syncPlayerData(player);
        }
    }

    private NBTTagList writeAllies() {
        return writeUuidList(allies);
    }

    private static NBTTagList writeUuidList(Set<UUID> values) {
        List<UUID> sorted = new ArrayList<>(values);
        sorted.sort(Comparator.comparing(UUID::toString));
        NBTTagList result = new NBTTagList();
        for (UUID value : sorted) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setLong(UUID_MOST_KEY, value.getMostSignificantBits());
            entry.setLong(UUID_LEAST_KEY, value.getLeastSignificantBits());
            result.appendTag(entry);
        }
        return result;
    }

    private static NBTTagList writeSpellList(Iterable<ResourceLocation> spells) {
        List<ResourceLocation> sorted = new ArrayList<>();
        spells.forEach(sorted::add);
        if (!(spells instanceof Deque<?>)) {
            sorted.sort(Comparator.comparing(ResourceLocation::toString));
        }
        NBTTagList result = new NBTTagList();
        for (ResourceLocation spell : sorted) {
            result.appendTag(new NBTTagString(spell.toString()));
        }
        return result;
    }

    private NBTTagList writeRecentSpells() {
        NBTTagList result = new NBTTagList();
        for (RecentSpellCast cast : recentSpells) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setString(RECENT_SPELL_KEY, cast.spellId.toString());
            entry.setLong(RECENT_TIME_KEY, cast.worldTime);
            result.appendTag(entry);
        }
        return result;
    }

    private NBTTagList writeTransportationDestinations() {
        NBTTagList result = new NBTTagList();
        for (TransportationDestination destination : transportationDestinations) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setInteger(DESTINATION_DIMENSION_KEY, destination.getDimension());
            entry.setInteger(DESTINATION_X_KEY, destination.getX());
            entry.setInteger(DESTINATION_Y_KEY, destination.getY());
            entry.setInteger(DESTINATION_Z_KEY, destination.getZ());
            result.appendTag(entry);
        }
        return result;
    }

    private static void setTagIfNotEmpty(NBTTagCompound parent, String key, NBTTagList list) {
        if (list.tagCount() > 0) {
            parent.setTag(key, list);
        }
    }

    private static void readSpellSet(NBTTagList list, SpellSnapshot spells, Set<ResourceLocation> destination) {
        int limit = Math.min(list.tagCount(), spells.size());
        for (int index = 0; index < limit; index++) {
            ResourceLocation spell = readKnownSpell(list.getStringTagAt(index), spells);
            if (spell != null && !SpellIds.NONE.equals(spell)) {
                destination.add(spell);
            }
        }
    }

    private void readAllies(NBTTagList list) {
        readUuidSet(list, allies, ALLY_LIMIT);
    }

    private static void readUuidSet(NBTTagList list, Set<UUID> destination, int maximumSize) {
        int limit = Math.min(list.tagCount(), maximumSize);
        for (int index = 0; index < limit; index++) {
            NBTTagCompound entry = list.getCompoundTagAt(index);
            UUID value = new UUID(entry.getLong(UUID_MOST_KEY), entry.getLong(UUID_LEAST_KEY));
            if (value.getMostSignificantBits() != 0 || value.getLeastSignificantBits() != 0) {
                destination.add(value);
            }
        }
    }

    private void readRecent(NBTTagList list, SpellSnapshot spells) {
        int limit = Math.min(list.tagCount(), RECENT_SPELL_LIMIT);
        for (int index = 0; index < limit; index++) {
            NBTTagCompound entry = list.getCompoundTagAt(index);
            ResourceLocation spell = readKnownSpell(entry.getString(RECENT_SPELL_KEY), spells);
            long worldTime = entry.getLong(RECENT_TIME_KEY);
            if (spell != null && worldTime >= 0) {
                recentSpells.addLast(new RecentSpellCast(spell, worldTime));
            }
        }
    }

    private void readTransportationDestinations(NBTTagList list) {
        int limit = Math.min(list.tagCount(), TRANSPORTATION_DESTINATION_READ_LIMIT);
        for (int index = 0; index < limit; index++) {
            if (transportationDestinations.size() >= TRANSPORTATION_DESTINATION_LIMIT) {
                break;
            }
            NBTTagCompound entry = list.getCompoundTagAt(index);
            int x = entry.getInteger(DESTINATION_X_KEY);
            int y = entry.getInteger(DESTINATION_Y_KEY);
            int z = entry.getInteger(DESTINATION_Z_KEY);
            if (!TransportationDestination.isValid(x, y, z)) {
                continue;
            }
            TransportationDestination destination = new TransportationDestination(
                entry.getInteger(DESTINATION_DIMENSION_KEY),
                x,
                y,
                z);
            if (!transportationDestinations.contains(destination)) {
                transportationDestinations.addLast(destination);
            }
        }
    }

    private void pruneExpiredRecentSpells(long worldTime, int expiryTicks) {
        if (worldTime < 0 || expiryTicks <= 0) {
            return;
        }
        recentSpells.removeIf(cast -> {
            long age = worldTime - cast.worldTime;
            return age < 0 || age >= expiryTicks;
        });
    }

    private long currentWorldTime() {
        return player == null || player.worldObj == null ? 0 : Math.max(0, player.worldObj.getTotalWorldTime());
    }

    private static SpellTier readTier(String value) {
        if (value == null || value.isEmpty()) {
            return SpellTier.NOVICE;
        }
        try {
            return SpellTier.fromSerializedName(value);
        } catch (IllegalArgumentException ignored) {
            return SpellTier.NOVICE;
        }
    }

    private static ResourceLocation readKnownSpell(String value, SpellSnapshot spells) {
        if (value == null || value.isEmpty()) {
            return null;
        }
        try {
            ResourceLocation spell = SpellIds.parse(value);
            return spells.get(spell) == null ? null : spell;
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private static final class RecentSpellCast {

        private final ResourceLocation spellId;
        private final long worldTime;

        private RecentSpellCast(ResourceLocation spellId, long worldTime) {
            this.spellId = spellId;
            this.worldTime = worldTime;
        }
    }
}
