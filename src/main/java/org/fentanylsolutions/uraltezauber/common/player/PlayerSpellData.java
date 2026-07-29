package org.fentanylsolutions.uraltezauber.common.player;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.common.IExtendedEntityProperties;
import net.minecraftforge.common.util.Constants.NBT;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.SpellSnapshot;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

public final class PlayerSpellData implements IExtendedEntityProperties {

    public static final String IDENTIFIER = UralteZauber.MODID + ":player_data";

    static final String NBT_KEY = "UralteZauberPlayer";
    public static final int DATA_VERSION = 1;
    static final int RECENT_SPELL_LIMIT = 8;
    static final int ALLY_LIMIT = 1024;

    private static final String VERSION_KEY = "version";
    private static final String DISCOVERED_KEY = "discovered";
    private static final String ALLIES_KEY = "allies";
    private static final String RECENT_KEY = "recent";
    private static final String UUID_MOST_KEY = "most";
    private static final String UUID_LEAST_KEY = "least";
    private static final String ACTIVE_SPELL_KEY = "activeSpell";
    private static final String ACTIVE_TICKS_KEY = "activeTicks";
    private static final String SCROLL_COOLDOWN_KEY = "scrollCooldown";

    private final Set<ResourceLocation> discoveredSpells = new LinkedHashSet<>();
    private final Set<UUID> allies = new LinkedHashSet<>();
    private final Deque<ResourceLocation> recentSpells = new ArrayDeque<>();

    private EntityPlayer player;
    private ResourceLocation activeSpell;
    private int activeTicks;
    private int scrollCooldownTicks;

    public static void register(EntityPlayer player) {
        if (get(player) == null) {
            player.registerExtendedProperties(IDENTIFIER, new PlayerSpellData());
        }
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
        syncIfChanged(changed);
        return changed;
    }

    public boolean clearDiscoveredSpells() {
        boolean changed = !discoveredSpells.isEmpty();
        discoveredSpells.clear();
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
        return Collections.unmodifiableList(new ArrayList<>(recentSpells));
    }

    public void recordRecentSpell(ResourceLocation spellId) {
        requireKnownSpell(spellId);
        addRecentSpell(spellId);
        syncOwner();
    }

    public void recordSuccessfulCast(ResourceLocation spellId) {
        requireKnownSpell(spellId);
        addRecentSpell(spellId);
        syncOwner();
    }

    private void addRecentSpell(ResourceLocation spellId) {
        recentSpells.remove(spellId);
        recentSpells.addFirst(spellId);
        while (recentSpells.size() > RECENT_SPELL_LIMIT) {
            recentSpells.removeLast();
        }
    }

    public ResourceLocation getActiveSpell() {
        return activeSpell;
    }

    public int getActiveTicks() {
        return activeTicks;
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
    }

    public void copyDurableFrom(PlayerSpellData source) {
        Objects.requireNonNull(source, "source");
        reset();
        discoveredSpells.addAll(source.discoveredSpells);
        allies.addAll(source.allies);
        recentSpells.addAll(source.recentSpells);
    }

    NBTTagCompound writePersistentData() {
        NBTTagCompound data = new NBTTagCompound();
        data.setInteger(VERSION_KEY, DATA_VERSION);
        setTagIfNotEmpty(data, DISCOVERED_KEY, writeSpellList(discoveredSpells));
        setTagIfNotEmpty(data, ALLIES_KEY, writeAllies());
        setTagIfNotEmpty(data, RECENT_KEY, writeSpellList(recentSpells));
        return data;
    }

    public NBTTagCompound writeSyncData() {
        NBTTagCompound data = writePersistentData();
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
        if (version != DATA_VERSION) {
            UralteZauber.LOG.warn("Ignoring unsupported player spell data version {}", version);
            return;
        }

        readSpellSet(data.getTagList(DISCOVERED_KEY, NBT.TAG_STRING), spells, discoveredSpells);
        readAllies(data.getTagList(ALLIES_KEY, NBT.TAG_COMPOUND));
        readRecent(data.getTagList(RECENT_KEY, NBT.TAG_STRING), spells);
    }

    public void readSyncData(NBTTagCompound data, SpellSnapshot spells) {
        readPersistentData(data, spells);
        ResourceLocation syncedActiveSpell = readKnownSpell(data.getString(ACTIVE_SPELL_KEY), spells);
        if (syncedActiveSpell != null) {
            activeSpell = syncedActiveSpell;
            activeTicks = Math.max(0, data.getInteger(ACTIVE_TICKS_KEY));
        }
        scrollCooldownTicks = Math.max(0, data.getInteger(SCROLL_COOLDOWN_KEY));
    }

    private void reset() {
        discoveredSpells.clear();
        allies.clear();
        recentSpells.clear();
        activeSpell = null;
        activeTicks = 0;
        scrollCooldownTicks = 0;
    }

    void clearTransientState() {
        activeSpell = null;
        activeTicks = 0;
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
        List<UUID> sorted = new ArrayList<>(allies);
        sorted.sort(Comparator.comparing(UUID::toString));
        NBTTagList result = new NBTTagList();
        for (UUID ally : sorted) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setLong(UUID_MOST_KEY, ally.getMostSignificantBits());
            entry.setLong(UUID_LEAST_KEY, ally.getLeastSignificantBits());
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

    private static void setTagIfNotEmpty(NBTTagCompound parent, String key, NBTTagList list) {
        if (list.tagCount() > 0) {
            parent.setTag(key, list);
        }
    }

    private static void readSpellSet(NBTTagList list, SpellSnapshot spells, Set<ResourceLocation> destination) {
        int limit = Math.min(list.tagCount(), spells.size());
        for (int index = 0; index < limit; index++) {
            ResourceLocation spell = readKnownSpell(list.getStringTagAt(index), spells);
            if (spell != null && !SpellIds.MAGIC_MISSILE.equals(spell) && !SpellIds.NONE.equals(spell)) {
                destination.add(spell);
            }
        }
    }

    private void readAllies(NBTTagList list) {
        int limit = Math.min(list.tagCount(), ALLY_LIMIT);
        for (int index = 0; index < limit; index++) {
            NBTTagCompound entry = list.getCompoundTagAt(index);
            UUID ally = new UUID(entry.getLong(UUID_MOST_KEY), entry.getLong(UUID_LEAST_KEY));
            if (ally.getMostSignificantBits() != 0 || ally.getLeastSignificantBits() != 0) {
                allies.add(ally);
            }
        }
    }

    private void readRecent(NBTTagList list, SpellSnapshot spells) {
        int limit = Math.min(list.tagCount(), RECENT_SPELL_LIMIT);
        for (int index = 0; index < limit; index++) {
            ResourceLocation spell = readKnownSpell(list.getStringTagAt(index), spells);
            if (spell != null && !recentSpells.contains(spell)) {
                recentSpells.addLast(spell);
            }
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
}
