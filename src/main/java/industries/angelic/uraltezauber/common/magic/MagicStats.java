package industries.angelic.uraltezauber.common.magic;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.World;
import net.minecraftforge.common.IExtendedEntityProperties;
import net.minecraftforge.common.util.Constants.NBT;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.player.PlayerSpellData;
import industries.angelic.uraltezauber.common.wand.WandParts;
import industries.angelic.uraltezauber.config.MagicConfig;
import industries.angelic.uraltezauber.config.MagicKnobsConfig;
import industries.angelic.uraltezauber.config.MagicProgressionConfig;

/**
 * A mage's own magic: one reserve of mana; their outflux and influx, the mana a tick they can channel out and take in;
 * for each magic element an affinity, which widens their outflux for its spells, steadies them and draws its pressure
 * faster; what the day has trained them in, which a night's sleep settles into growth; and the stamina and composure
 * that drawing wears down. The server owns it; the client holds the copy its owner was last sent.
 * <p>
 * Outflux, influx and the reserve are kept as they would be with their {@link MagicKnobsConfig} knobs at 1, and read
 * through the knobs, so that turning one changes every mage at once.
 */
public final class MagicStats implements IExtendedEntityProperties {

    public static final String IDENTIFIER = UralteZauber.MODID + ":magic";
    public static final int DATA_VERSION = 8;
    static final String NBT_KEY = "UralteZauberMagic";
    private static final int ELEMENTS = MagicElement.values().length;
    private static final int SYNC_INTERVAL = 5;
    /** Ticks between checks whether what others sense of the mage has changed enough to tell them. */
    private static final int PRESENCE_INTERVAL = 10;

    /** For each element, how many times the usual outflux its spells can be channelled out at, and how steadily. */
    private final double[] affinity = new double[ELEMENTS];
    /** Mana a second each element presses into the mage where they stand, after affinity. */
    private final double[] pressure = new double[ELEMENTS];
    /** The most mana a tick the mage can push out, and take in, before their knobs. */
    private double outflux, influx;
    /** The reserve's size and the mana in it, before the reserve knob. */
    private double capacity, reserve;
    /** Mana leeched, as from a Font of Mana's ring, waiting to be taken in within the influx; never saved. */
    private double leeching;
    private CrystalTap tap;
    private double stamina, composure;
    private double maxStamina, maxComposure;
    private int regenPause;
    /** The overworld day the mage last saw dawn on, or -1 before they have been counted. */
    private long lastDay = -1;
    /** What the day has trained, settled into growth by a night's sleep. */
    private double channelTraining, reserveTraining;
    private final double[] affinityTraining = new double[ELEMENTS];

    private EntityPlayer player;
    private boolean watching, dirty = true;
    private int syncCooldown;
    private MagicDraw.Result lastDraw;
    private String lastDrawLabel = "", lastRoll = "";
    /** What the players who see this mage were last told of them. */
    private final double[] sentAffinity = new double[ELEMENTS];
    private double sentStamina = -1, sentComposure = -1;

    public MagicStats() {
        reset();
        // In debug mode the numbers show from the start; /uzmagic debug still toggles them
        watching = UralteZauber.isDebugMode();
    }

    public static void register(EntityPlayer player) {
        if (get(player) == null) player.registerExtendedProperties(IDENTIFIER, new MagicStats());
    }

    public static MagicStats get(EntityPlayer player) {
        IExtendedEntityProperties properties = player.getExtendedProperties(IDENTIFIER);
        return properties instanceof MagicStats stats ? stats : null;
    }

    public static MagicStats getOrCreate(EntityPlayer player) {
        MagicStats stats = get(player);
        if (stats == null) {
            stats = new MagicStats();
            player.registerExtendedProperties(IDENTIFIER, stats);
            stats.init(player, player.worldObj);
        }
        return stats;
    }

    /** Back to a new player's values: a novice, everything neutral, everything full. */
    public void reset() {
        Arrays.fill(affinity, 1);
        Arrays.fill(pressure, 0);
        capacity = MagicConfig.startingReserve;
        reserve = capacity;
        outflux = MagicConfig.startingOutflux;
        influx = MagicConfig.startingInflux;
        maxStamina = MagicConfig.maxStamina;
        maxComposure = MagicConfig.maxComposure;
        stamina = maxStamina;
        composure = maxComposure;
        regenPause = 0;
        lastDay = -1;
        clearTraining();
        lastDraw = null;
        lastDrawLabel = "";
        lastRoll = "";
        markDirty();
    }

    @Override
    public void init(Entity entity, World world) {
        if (!(entity instanceof EntityPlayer owner))
            throw new IllegalArgumentException("Magic stats can only be attached to players");
        player = owner;
    }

    @Override
    public void saveNBTData(NBTTagCompound compound) {
        NBTTagCompound nbt = new NBTTagCompound();
        nbt.setInteger("version", DATA_VERSION);
        nbt.setDouble("capacity", capacity);
        nbt.setDouble("reserve", reserve);
        nbt.setDouble("outflux", outflux);
        nbt.setDouble("influx", influx);
        nbt.setDouble("stamina", stamina);
        nbt.setDouble("composure", composure);
        nbt.setLong("day", lastDay);
        nbt.setTag("affinity", perElement(affinity));
        NBTTagCompound training = new NBTTagCompound();
        training.setDouble("channel", channelTraining);
        training.setDouble("reserve", reserveTraining);
        training.setTag("affinity", perElement(affinityTraining));
        nbt.setTag("training", training);
        compound.setTag(NBT_KEY, nbt);
    }

    private static NBTTagCompound perElement(double[] values) {
        NBTTagCompound nbt = new NBTTagCompound();
        for (MagicElement element : MagicElement.values())
            nbt.setDouble(element.getSerializedName(), values[element.ordinal()]);
        return nbt;
    }

    @Override
    public void loadNBTData(NBTTagCompound compound) {
        reset();
        if (!compound.hasKey(NBT_KEY, NBT.TAG_COMPOUND)) return;
        NBTTagCompound nbt = compound.getCompoundTag(NBT_KEY);
        // A save of any other version starts afresh
        if (nbt.getInteger("version") != DATA_VERSION) return;
        // Saved as they are kept, before their knobs
        capacity = Math.max(0.01, finite(nbt.getDouble("capacity"), MagicConfig.startingReserve));
        reserve = Math.max(0, Math.min(capacity, finite(nbt.getDouble("reserve"), 0)));
        outflux = Math.max(0.01, finite(nbt.getDouble("outflux"), MagicConfig.startingOutflux));
        influx = Math.max(0.001, finite(nbt.getDouble("influx"), MagicConfig.startingInflux));
        setStamina(nbt.getDouble("stamina"));
        setComposure(nbt.getDouble("composure"));
        lastDay = nbt.hasKey("day") ? nbt.getLong("day") : -1;
        NBTTagCompound affinities = nbt.getCompoundTag("affinity"), training = nbt.getCompoundTag("training"),
            affinityTrained = training.getCompoundTag("affinity");
        for (MagicElement element : MagicElement.values()) {
            String name = element.getSerializedName();
            if (affinities.hasKey(name)) setAffinity(element, affinities.getDouble(name));
            affinityTraining[element.ordinal()] = Math.max(0, affinityTrained.getDouble(name));
        }
        channelTraining = Math.max(0, training.getDouble("channel"));
        reserveTraining = Math.max(0, training.getDouble("reserve"));
    }

    /**
     * Respawning keeps what the mage has grown into and their state of mind, but not the mana, exhaustion or unslept
     * training of their death.
     */
    public void copyFrom(MagicStats original, boolean death) {
        System.arraycopy(original.affinity, 0, affinity, 0, ELEMENTS);
        if (!death) {
            channelTraining = original.channelTraining;
            reserveTraining = original.reserveTraining;
            System.arraycopy(original.affinityTraining, 0, affinityTraining, 0, ELEMENTS);
        }
        capacity = original.capacity;
        outflux = original.outflux;
        influx = original.influx;
        composure = original.composure;
        reserve = death ? 0 : original.reserve;
        stamina = death ? maxStamina : original.stamina;
        watching = original.watching;
        lastDay = original.lastDay;
        markDirty();
    }

    // Effective values

    /** An element's affinity: what widens the channel for its spells, steadies them and draws its pressure. */
    public double effectiveAffinity(MagicElement element) {
        return Math.max(MagicDraw.MIN_AFFINITY, affinity[element.ordinal()]);
    }

    public double effectiveAffinity(SpellElement element) {
        return effectiveAffinity(MagicElement.of(element));
    }

    public double composureMultiplier() {
        return MagicDraw.composureMultiplier(composure, maxComposure, MagicConfig.composureStrain);
    }

    /** The chance a spell of this element, with this instability and strain, misfires for this mage now. */
    public double instability(double base, double strain, SpellElement element) {
        return MagicDraw.instability(
            base * MagicKnobsConfig.misfires,
            strain * MagicConfig.instabilityPerStrain,
            composureMultiplier(),
            effectiveAffinity(element));
    }

    /** The chance this cast misfires: the harder it pushes against the mage's outflux, the likelier. */
    public double castInstability(ChannelProfile profile, SpellElement element, MagicDraw.Result draw, ItemStack wand) {
        WandParts parts = WandParts.read(wand);
        double base = profile.instability() * (parts == null ? 1 : parts.misfireMultiplier());
        return instability(base, draw.load() * draw.load(), element);
    }

    /** Mana a tick this mage can channel out spells of an element: their outflux, widened by its affinity. */
    public double outflux(MagicElement element) {
        return getOutflux() * effectiveAffinity(element);
    }

    public double outflux(SpellElement element) {
        return outflux(MagicElement.of(element));
    }

    /** What casting {@code cost} of an element over {@code ticks} would do now, without doing it. */
    public MagicDraw.Result preview(SpellElement element, double cost, int ticks) {
        return MagicDraw.cast(cost, getReserve(), outflux(element), ticks, composureMultiplier(), staminaPerOutflux());
    }

    /** What casting a channelled spell at this notch would do now. */
    public MagicDraw.Result preview(ChannelProfile profile, int notch, SpellElement element) {
        return preview(element, profile.cost(notch), profile.formationTicks());
    }

    /** What meeting a blow of {@code force} would do now. */
    public MagicDraw.Result previewBlock(SpellElement element, double force) {
        return MagicDraw.block(
            force,
            getReserve(),
            outflux(element),
            composureMultiplier(),
            staminaPerOutflux(),
            MagicConfig.forcefield.shatterStaminaPerMana * MagicKnobsConfig.staminaCost);
    }

    /** Stamina a draw costs for each full outflux's worth of mana it takes. */
    private static double staminaPerOutflux() {
        return MagicConfig.staminaPerOutflux * MagicKnobsConfig.staminaCost;
    }

    /** Stamina a cast spread over {@code ticks} at this load would cost this mage now. */
    public double staminaFor(double load, int ticks) {
        return Math.max(1, ticks) * Math.max(0, load) * staminaPerOutflux() * composureMultiplier();
    }

    /** The capacity a spell requires, which can exceed the mana it actually draws each tick. */
    public double flowOf(ChannelProfile profile, int notch, SpellElement element) {
        return profile.requiredFlux(notch);
    }

    /**
     * Whether this mage can push the spell at this notch: each tick of it fits within their outflux for its element.
     * Nothing more can be cast. A spell whose weakest form does not fit is beyond them: there are no tiers, only this.
     */
    public boolean canChannel(ChannelProfile profile, int notch, SpellElement element) {
        return flowOf(profile, notch, element) <= outflux(element) * (1 + 1.0E-9);
    }

    /** The circle bears most of the strain. A bench cannot draw on the mage's health. */
    public MagicDraw.Result assemblyDraw(SpellElement element, int mana) {
        return MagicDraw.cast(mana, getReserve(), outflux(element), 1, composureMultiplier(), staminaPerOutflux() * .1);
    }

    public boolean feedAssembly(SpellElement element, int mana) {
        MagicDraw.Result draw = assemblyDraw(element, mana);
        if (!draw.covers() || !draw.fits() || stamina + 1e-9 < draw.staminaDrain()) return false;
        take(draw, element, "wand fusion", true);
        return true;
    }

    // Changes made by drawing

    /**
     * Takes a draw's covered mana from the reserve and its drain from stamina, trains the mage by it, and pauses
     * stamina regeneration unless it is upkeep. Returns any stamina the drain could not take.
     */
    double take(MagicDraw.Result draw, SpellElement element, String label, boolean pausesRegen) {
        reserve = Math.max(0, reserve - draw.covered() / MagicKnobsConfig.reserve);
        train(MagicElement.of(element), draw);
        if (pausesRegen) regenPause = (int) Math.round(MagicConfig.staminaRegenDelay * 20);
        lastDraw = draw;
        lastDrawLabel = label;
        double unpaid = drainStamina(draw.staminaDrain());
        markDirty();
        return unpaid;
    }

    /**
     * A draw's training: its load above the training load trains the channel, outflux and influx, and the share of the
     * reserve it drew trains the reserve and its element's affinity.
     */
    private void train(MagicElement element, MagicDraw.Result draw) {
        channelTraining += MagicGrowth.channelTraining(draw.load());
        double drawn = draw.covered() / Math.max(1, getCapacity());
        reserveTraining += drawn;
        if (element.playable()) affinityTraining[element.ordinal()] += drawn;
    }

    /** Drains stamina, returning what it could not cover. */
    public double drainStamina(double amount) {
        if (amount <= 0) return 0;
        double before = stamina;
        stamina = Math.max(0, stamina - amount);
        markDirty();
        return Math.max(0, amount - before);
    }

    public void pauseRegen() {
        regenPause = (int) Math.round(MagicConfig.staminaRegenDelay * 20);
    }

    public void loseComposure(double amount) {
        if (amount <= 0) return;
        composure = Math.max(0, composure - amount);
        markDirty();
    }

    public void gainComposure(double amount) {
        if (amount <= 0) return;
        composure = Math.min(maxComposure, composure + amount);
        markDirty();
    }

    public void noteRoll(String roll) {
        lastRoll = roll;
        markDirty();
    }

    /**
     * One server tick: take in what the surroundings press in, up to the influx, and suffer what presses beyond it;
     * regenerate stamina; and keep the client told.
     */
    void tick() {
        if (player == null || player.worldObj == null || player.worldObj.isRemote) return;
        if (player.ticksExisted % 20 == 0) MagicEnvironment.weigh(player, pressure, this);
        long today = day(player.worldObj);
        if (lastDay < 0 || today < lastDay) lastDay = today;
        else if (today > lastDay) {
            // However many days passed, as while logged out, the practice settles once
            lastDay = today;
            dawn();
        }
        double pressing = totalPressure() / 20, influx = getInflux();
        if (reserve < capacity && pressing > 0) {
            reserve = Math.min(capacity, reserve + Math.min(pressing, influx) / MagicKnobsConfig.reserve);
            markDirty();
        }
        // Leeched mana comes in through what the influx has left free this tick; what waits too long is lost
        double free = Math.max(0, influx - Math.min(pressing, influx));
        if (leeching > 0 && free > 0 && reserve < capacity) {
            double taken = Math.min(leeching, free);
            reserve = Math.min(capacity, reserve + taken / MagicKnobsConfig.reserve);
            free -= taken;
            leeching -= taken;
            markDirty();
        }
        if (tap != null && !tap.tick(player, this, free)) {
            tap.end(player);
            tap = null;
        }
        double over = MagicDraw.overpressure(pressing, influx);
        if (over > 0) {
            pauseRegen();
            MagicChanneling.strain(player, over * MagicConfig.overpressureStamina * MagicKnobsConfig.staminaCost / 20);
        } else if (regenPause > 0) regenPause--;
        else if (stamina < maxStamina) {
            stamina = Math.min(maxStamina, stamina + MagicConfig.staminaRegenPerSecond / 20);
            markDirty();
        }
        if (player.ticksExisted % PRESENCE_INTERVAL == 0 && player instanceof EntityPlayerMP mage
            && presenceChanged()) {
            UralteZauberNetwork.syncMagicPresence(mage);
            System.arraycopy(affinity, 0, sentAffinity, 0, ELEMENTS);
            sentStamina = stamina;
            sentComposure = composure;
        }
        if (syncCooldown > 0) syncCooldown--;
        if (dirty && syncCooldown == 0 && player instanceof EntityPlayerMP owner) {
            UralteZauberNetwork.syncMagicStats(owner);
            dirty = false;
            syncCooldown = SYNC_INTERVAL;
        }
    }

    /** Whether what others sense of the mage has changed by more than a glance would show. */
    private boolean presenceChanged() {
        if (Math.abs(stamina - sentStamina) > 0.5 || Math.abs(composure - sentComposure) > 0.5) return true;
        for (int e = 0; e < ELEMENTS; e++) if (Math.abs(affinity[e] - sentAffinity[e]) > 1.0E-3) return true;
        return false;
    }

    /** Copies what was sensed of another mage into this client-side copy of them. */
    public void receivePresence(double[] affinity, double stamina, double maxStamina, double composure,
        double maxComposure) {
        System.arraycopy(affinity, 0, this.affinity, 0, ELEMENTS);
        this.maxStamina = maxStamina;
        this.maxComposure = maxComposure;
        this.stamina = stamina;
        this.composure = composure;
    }

    // Growth

    /** The day the overworld's clock is on; every dimension's time follows it. */
    private static long day(World fallback) {
        World overworld = net.minecraftforge.common.DimensionManager.getWorld(0);
        return (overworld != null ? overworld : fallback).getWorldTime() / 24000L;
    }

    /** A night slept through: stamina returns. */
    public void slept() {
        stamina = maxStamina;
        markDirty();
    }

    /**
     * Dawn, for every mage, asleep or not: the day's training settles into growth, and the mage is told what grew.
     */
    public void dawn() {
        List<IChatComponent> grown = settle();
        if (!grown.isEmpty() && player != null) {
            PlayerSpellData.getOrCreate(player)
                .recordGrowth(day(player.worldObj), grown);
            IChatComponent message = new ChatComponentTranslation("message.uraltezauber.growth");
            for (int i = 0; i < grown.size(); i++) message.appendSibling(new ChatComponentText(i == 0 ? " " : ", "))
                .appendSibling(grown.get(i));
            player.addChatMessage(message);
        }
        markDirty();
    }

    /**
     * Settles the day's training into growth along each stat's curve, and clears it. Pushing near the outflux grows the
     * channel, outflux and influx alike; drawing mana grows the reserve, and the affinity of its element. Returns a
     * line for each stat that grew.
     */
    public List<IChatComponent> settle() {
        List<IChatComponent> grown = new ArrayList<>();
        double channel = channelTraining / MagicProgressionConfig.channelPracticePerDay;
        // The curves run on the values as they are kept, before their knobs; the mage is told them after
        double before = outflux;
        outflux = MagicGrowth.grow(outflux, MagicConfig.startingOutflux, MagicProgressionConfig.masterOutflux, channel);
        note(grown, "uraltezauber.stat.outflux", before * MagicKnobsConfig.outflux, getOutflux());
        before = influx;
        influx = MagicGrowth.grow(influx, MagicConfig.startingInflux, MagicProgressionConfig.masterInflux, channel);
        note(grown, "uraltezauber.stat.influx", before * MagicKnobsConfig.influx, getInflux());
        before = capacity;
        capacity = MagicGrowth.grow(
            capacity,
            MagicConfig.startingReserve,
            MagicProgressionConfig.masterReserve,
            reserveTraining / MagicProgressionConfig.reservePracticePerDay);
        note(grown, "uraltezauber.stat.reserve", before * MagicKnobsConfig.reserve, getCapacity());
        for (MagicElement element : MagicElement.values()) {
            if (!element.playable()) continue;
            int e = element.ordinal();
            before = affinity[e];
            affinity[e] = MagicGrowth.grow(
                affinity[e],
                1,
                MagicProgressionConfig.masterAffinity,
                affinityTraining[e] / MagicProgressionConfig.affinityPracticePerDay);
            note(
                grown,
                new ChatComponentTranslation(
                    "uraltezauber.stat.element_affinity",
                    new ChatComponentTranslation(element.getTranslationKey())),
                before,
                affinity[e]);
        }
        clearTraining();
        markDirty();
        return grown;
    }

    private static void note(List<IChatComponent> grown, String stat, double before, double after) {
        note(grown, new ChatComponentTranslation(stat), before, after);
    }

    private static void note(List<IChatComponent> grown, IChatComponent stat, double before, double after) {
        if (after - before < 1.0E-3) return;
        grown.add(
            stat.appendSibling(
                new ChatComponentText(String.format(Locale.ROOT, " %s → %s", number(before), number(after)))));
    }

    /** Short, but fine enough that a night's growth shows: more places the smaller the value. */
    private static String number(double value) {
        String pattern = value >= 100 ? "%.0f" : value >= 10 ? "%.1f" : value >= 1 ? "%.2f" : "%.3f";
        return String.format(Locale.ROOT, pattern, value);
    }

    private void clearTraining() {
        channelTraining = reserveTraining = 0;
        Arrays.fill(affinityTraining, 0);
    }

    /**
     * Makes the mage what {@code days} of full practice make a new player's channel and reserve, with a full reserve
     * and full stamina; affinities stay as they are. For tuning.
     */
    public void practised(double days) {
        outflux = MagicGrowth.valueAt(MagicConfig.startingOutflux, MagicProgressionConfig.masterOutflux, days);
        influx = MagicGrowth.valueAt(MagicConfig.startingInflux, MagicProgressionConfig.masterInflux, days);
        capacity = MagicGrowth.valueAt(MagicConfig.startingReserve, MagicProgressionConfig.masterReserve, days);
        reserve = capacity;
        stamina = maxStamina;
        markDirty();
    }

    /** Whether the mage's channel and reserve stand where {@code days} of full practice lead a new player. */
    public boolean isPractised(double days) {
        return close(
            outflux,
            MagicGrowth.valueAt(MagicConfig.startingOutflux, MagicProgressionConfig.masterOutflux, days))
            && close(influx, MagicGrowth.valueAt(MagicConfig.startingInflux, MagicProgressionConfig.masterInflux, days))
            && close(
                capacity,
                MagicGrowth.valueAt(MagicConfig.startingReserve, MagicProgressionConfig.masterReserve, days));
    }

    private static boolean close(double a, double b) {
        return Math.abs(a - b) <= 1.0E-6 * Math.max(1, Math.abs(b));
    }

    /** How many days of full practice the mage's outflux stands for. */
    public double channelDays() {
        return MagicGrowth.daysAt(MagicConfig.startingOutflux, MagicProgressionConfig.masterOutflux, outflux);
    }

    /** How many days of full practice the mage's reserve stands for. */
    public double reserveDays() {
        return MagicGrowth.daysAt(MagicConfig.startingReserve, MagicProgressionConfig.masterReserve, capacity);
    }

    /** How many days of full practice the mage's affinity in this element stands for. */
    public double affinityDays(MagicElement element) {
        return MagicGrowth.daysAt(1, MagicProgressionConfig.masterAffinity, affinity[element.ordinal()]);
    }

    public double getChannelTraining() {
        return channelTraining;
    }

    public double getAffinityTraining(MagicElement element) {
        return affinityTraining[element.ordinal()];
    }

    public double getReserveTraining() {
        return reserveTraining;
    }

    public void markDirty() {
        dirty = true;
    }

    /** Sends the owner the current values on the next tick, regardless of the usual pace. */
    public void syncNow() {
        dirty = true;
        syncCooldown = 0;
    }

    /**
     * Everything the owner is sent, as one plain value, the debug details only while they watch: outflux, influx and
     * the reserve as they are kept, before their knobs.
     */
    public static final class Snapshot {

        public double capacity, reserve, outflux, influx, stamina, maxStamina, composure, maxComposure;
        public final double[] affinity = new double[ELEMENTS], pressure = new double[ELEMENTS],
            affinityTraining = new double[ELEMENTS];
        public double channelTraining, reserveTraining;
        public boolean watching;
        public MagicDraw.Result lastDraw;
        public String lastDrawLabel = "", lastRoll = "";
    }

    /** This mage's values as a snapshot to send. */
    public Snapshot snapshot() {
        Snapshot snapshot = new Snapshot();
        snapshot.capacity = capacity;
        snapshot.reserve = reserve;
        snapshot.outflux = outflux;
        snapshot.influx = influx;
        snapshot.stamina = stamina;
        snapshot.maxStamina = maxStamina;
        snapshot.composure = composure;
        snapshot.maxComposure = maxComposure;
        System.arraycopy(affinity, 0, snapshot.affinity, 0, ELEMENTS);
        System.arraycopy(pressure, 0, snapshot.pressure, 0, ELEMENTS);
        System.arraycopy(affinityTraining, 0, snapshot.affinityTraining, 0, ELEMENTS);
        snapshot.channelTraining = channelTraining;
        snapshot.reserveTraining = reserveTraining;
        snapshot.watching = watching;
        snapshot.lastDraw = lastDraw;
        snapshot.lastDrawLabel = lastDrawLabel;
        snapshot.lastRoll = lastRoll;
        return snapshot;
    }

    /** Copies a synced snapshot into this client-side copy. */
    public void receive(Snapshot snapshot) {
        capacity = snapshot.capacity;
        reserve = snapshot.reserve;
        outflux = snapshot.outflux;
        influx = snapshot.influx;
        stamina = snapshot.stamina;
        maxStamina = snapshot.maxStamina;
        composure = snapshot.composure;
        maxComposure = snapshot.maxComposure;
        System.arraycopy(snapshot.affinity, 0, affinity, 0, ELEMENTS);
        System.arraycopy(snapshot.pressure, 0, pressure, 0, ELEMENTS);
        System.arraycopy(snapshot.affinityTraining, 0, affinityTraining, 0, ELEMENTS);
        channelTraining = snapshot.channelTraining;
        reserveTraining = snapshot.reserveTraining;
        watching = snapshot.watching;
        lastDraw = snapshot.lastDraw;
        lastDrawLabel = snapshot.lastDrawLabel;
        lastRoll = snapshot.lastRoll;
    }

    // Plain values

    /** The most mana the reserve holds. */
    public double getCapacity() {
        return capacity * MagicKnobsConfig.reserve;
    }

    public void setCapacity(double value) {
        capacity = Math.max(1, finite(value, MagicConfig.startingReserve * MagicKnobsConfig.reserve))
            / MagicKnobsConfig.reserve;
        reserve = Math.min(reserve, capacity);
        markDirty();
    }

    /** The mana in the reserve. */
    public double getReserve() {
        return reserve * MagicKnobsConfig.reserve;
    }

    public void setReserve(double value) {
        reserve = Math.max(0, Math.min(capacity, finite(value, 0) / MagicKnobsConfig.reserve));
        markDirty();
    }

    /** The most mana a tick this mage can push out. */
    public double getOutflux() {
        return outflux * MagicKnobsConfig.outflux;
    }

    public void setOutflux(double value) {
        outflux = Math.max(0.01, finite(value, MagicConfig.startingOutflux * MagicKnobsConfig.outflux))
            / MagicKnobsConfig.outflux;
        markDirty();
    }

    /** Ambient and already leeched mana arrive first, so none of a finite crystal goes to waste. */
    public void tapCrystal(int x, int y, int z) {
        if (tap == null && reserve < capacity) tap = CrystalTap.begin(player, x, y, z);
    }

    /** Seconds' worth of influx leeched mana may wait to come in before the rest is lost. */
    private static final double LEECH_SECONDS = 2;

    /**
     * Leeches {@code mana}, as an ally in a Font of Mana's ring does from what its totem harms: it comes into the
     * reserve over the next ticks, within the influx the land leaves free.
     */
    public void leech(double mana) {
        if (mana > 0 && Double.isFinite(mana)) leeching = Math.min(leeching + mana, getInflux() * 20 * LEECH_SECONDS);
    }

    /** Leeched mana still waiting to come in. */
    public double getLeeching() {
        return leeching;
    }

    /** The most mana a tick this mage can take in. */
    public double getInflux() {
        return influx * MagicKnobsConfig.influx;
    }

    public void setInflux(double value) {
        influx = Math.max(0.001, finite(value, MagicConfig.startingInflux * MagicKnobsConfig.influx))
            / MagicKnobsConfig.influx;
        markDirty();
    }

    public double getAffinity(MagicElement element) {
        return affinity[element.ordinal()];
    }

    public double getAffinity(SpellElement element) {
        return getAffinity(MagicElement.of(element));
    }

    public void setAffinity(MagicElement element, double value) {
        affinity[element.ordinal()] = Math.max(MagicDraw.MIN_AFFINITY, finite(value, 1));
        markDirty();
    }

    public void setAffinity(SpellElement element, double value) {
        setAffinity(MagicElement.of(element), value);
    }

    public double getStamina() {
        return stamina;
    }

    public void setStamina(double value) {
        stamina = Math.max(0, Math.min(maxStamina, finite(value, maxStamina)));
        markDirty();
    }

    public double getMaxStamina() {
        return maxStamina;
    }

    public double getComposure() {
        return composure;
    }

    public void setComposure(double value) {
        composure = Math.max(0, Math.min(maxComposure, finite(value, maxComposure)));
        markDirty();
    }

    public double getMaxComposure() {
        return maxComposure;
    }

    /** Mana a second this element presses in where the mage stands, after affinity. */
    public double getPressure(MagicElement element) {
        return pressure[element.ordinal()];
    }

    /** Mana a second all the elements a player can take in press in where the mage stands. */
    public double totalPressure() {
        double sum = 0;
        for (MagicElement element : MagicElement.values()) if (element.playable()) sum += pressure[element.ordinal()];
        return sum;
    }

    public boolean isWatching() {
        return watching;
    }

    public void setWatching(boolean watching) {
        this.watching = watching;
        syncNow();
    }

    public MagicDraw.Result getLastDraw() {
        return lastDraw;
    }

    public String getLastDrawLabel() {
        return lastDrawLabel;
    }

    public String getLastRoll() {
        return lastRoll;
    }

    private static double finite(double value, double fallback) {
        return Double.isFinite(value) ? value : fallback;
    }
}
