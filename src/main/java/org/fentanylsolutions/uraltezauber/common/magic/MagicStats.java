package org.fentanylsolutions.uraltezauber.common.magic;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.World;
import net.minecraftforge.common.IExtendedEntityProperties;
import net.minecraftforge.common.util.Constants.NBT;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.config.ForcefieldConfig;
import org.fentanylsolutions.uraltezauber.config.MagicConfig;
import org.fentanylsolutions.uraltezauber.config.MagicKnobsConfig;
import org.fentanylsolutions.uraltezauber.config.MagicProgressionConfig;

/**
 * A mage's own magic: one reserve of mana; their outflux and influx, the mana a tick they can channel out and take in;
 * for each magic element an affinity, which widens their outflux for its spells, steadies them and draws its pressure
 * faster; their stage and the foci of their breakthroughs; what the day has trained them in; and the stamina and
 * composure that drawing wears down. The server owns it; the client holds the copy its owner was last sent.
 * <p>
 * Outflux, influx and the reserve are kept as they would be with their {@link MagicKnobsConfig} knobs at 1, and read
 * through the knobs, so that turning one changes every mage at once.
 */
public final class MagicStats implements IExtendedEntityProperties {

    public static final String IDENTIFIER = UralteZauber.MODID + ":magic";
    public static final int DATA_VERSION = 7;
    static final String NBT_KEY = "UralteZauberMagic";
    private static final int ELEMENTS = MagicElement.values().length;
    private static final int SYNC_INTERVAL = 5;

    /** For each element, how many times the usual outflux its spells can be channelled out at, and how steadily. */
    private final double[] affinity = new double[ELEMENTS];
    /** Mana a second each element presses into the mage where they stand, after affinity. */
    private final double[] pressure = new double[ELEMENTS];
    /** The most mana a tick the mage can push out, and take in, before their knobs. */
    private double outflux, influx;
    /** The reserve's size and the mana in it, before the reserve knob. */
    private double capacity, reserve;
    private double stamina, composure;
    private double maxStamina, maxComposure;
    private int regenPause;
    /** Stage breakthroughs made: 0 a novice, 1 an apprentice, 2 advanced, 3 a master. */
    private int stage;
    /** Projective, Receptive and Reservoir foci taken at breakthroughs, and how often each element was focused on. */
    private int projective, receptive, reservoirs;
    private final int[] foci = new int[ELEMENTS];
    /** What the day has trained, settled into growth by a night's sleep. */
    private double outfluxTraining, influxTraining, reserveTraining;
    private final double[] affinityTraining = new double[ELEMENTS];

    private EntityPlayer player;
    private boolean watching, dirty = true;
    private int syncCooldown;
    private MagicDraw.Result lastDraw;
    private String lastDrawLabel = "", lastRoll = "";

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
        stage = 0;
        projective = receptive = reservoirs = 0;
        Arrays.fill(foci, 0);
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
        nbt.setInteger("projective", projective);
        nbt.setInteger("receptive", receptive);
        nbt.setDouble("stamina", stamina);
        nbt.setDouble("composure", composure);
        nbt.setInteger("stage", stage);
        nbt.setInteger("reservoirs", reservoirs);
        nbt.setTag("affinity", perElement(affinity));
        NBTTagCompound focused = new NBTTagCompound();
        for (MagicElement element : MagicElement.values())
            focused.setInteger(element.getSerializedName(), foci[element.ordinal()]);
        nbt.setTag("foci", focused);
        NBTTagCompound training = new NBTTagCompound();
        training.setDouble("outflux", outfluxTraining);
        training.setDouble("influx", influxTraining);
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
        projective = Math.max(0, nbt.getInteger("projective"));
        receptive = Math.max(0, nbt.getInteger("receptive"));
        setStage(nbt.getInteger("stage"));
        reservoirs = Math.max(0, nbt.getInteger("reservoirs"));
        NBTTagCompound affinities = nbt.getCompoundTag("affinity"), focused = nbt.getCompoundTag("foci"),
            training = nbt.getCompoundTag("training"), affinityTrained = training.getCompoundTag("affinity");
        for (MagicElement element : MagicElement.values()) {
            String name = element.getSerializedName();
            if (affinities.hasKey(name)) setAffinity(element, affinities.getDouble(name));
            foci[element.ordinal()] = Math.max(0, focused.getInteger(name));
            affinityTraining[element.ordinal()] = Math.max(0, affinityTrained.getDouble(name));
        }
        outfluxTraining = Math.max(0, training.getDouble("outflux"));
        influxTraining = Math.max(0, training.getDouble("influx"));
        reserveTraining = Math.max(0, training.getDouble("reserve"));
    }

    /**
     * Respawning keeps what the mage is, their breakthroughs and their state of mind, but not the mana, exhaustion or
     * unslept training of their death.
     */
    public void copyFrom(MagicStats original, boolean death) {
        System.arraycopy(original.affinity, 0, affinity, 0, ELEMENTS);
        stage = original.stage;
        reservoirs = original.reservoirs;
        System.arraycopy(original.foci, 0, foci, 0, ELEMENTS);
        if (!death) {
            outfluxTraining = original.outfluxTraining;
            influxTraining = original.influxTraining;
            reserveTraining = original.reserveTraining;
            System.arraycopy(original.affinityTraining, 0, affinityTraining, 0, ELEMENTS);
        }
        capacity = original.capacity;
        outflux = original.outflux;
        influx = original.influx;
        projective = original.projective;
        receptive = original.receptive;
        composure = original.composure;
        reserve = death ? 0 : original.reserve;
        stamina = death ? maxStamina : original.stamina;
        watching = original.watching;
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
    public double castInstability(ChannelProfile profile, SpellElement element, MagicDraw.Result draw) {
        return instability(profile.instability(), draw.load() * draw.load(), element);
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

    /** What casting a channelled spell in this shape would do now. */
    public MagicDraw.Result preview(ChannelProfile profile, int[] steps, SpellElement element) {
        return preview(element, profile.cost(steps), profile.formationTicks());
    }

    /** What meeting a blow of {@code force} would do now. */
    public MagicDraw.Result previewBlock(SpellElement element, double force) {
        return MagicDraw.block(
            force,
            getReserve(),
            outflux(element),
            composureMultiplier(),
            staminaPerOutflux(),
            ForcefieldConfig.shatterStaminaPerMana * MagicKnobsConfig.staminaCost);
    }

    /** Stamina a draw costs for each full outflux's worth of mana it takes. */
    private static double staminaPerOutflux() {
        return MagicConfig.staminaPerOutflux * MagicKnobsConfig.staminaCost;
    }

    /** Stamina a cast spread over {@code ticks} at this load would cost this mage now. */
    public double staminaFor(double load, int ticks) {
        return Math.max(1, ticks) * Math.max(0, load) * staminaPerOutflux() * composureMultiplier();
    }

    /** Mana a tick a spell in this shape needs channelled out: the same for every mage. */
    public double flowOf(ChannelProfile profile, int[] steps, SpellElement element) {
        return Math.max(0, profile.cost(steps)) / profile.formationTicks();
    }

    /**
     * Whether this mage can push the spell in this shape: each tick of it fits within their outflux for its element.
     * Nothing more can be cast. A spell whose weakest form does not fit is beyond them: there are no tiers, only this.
     */
    public boolean canChannel(ChannelProfile profile, int[] steps, SpellElement element) {
        return flowOf(profile, steps, element) <= outflux(element) * (1 + 1.0E-9);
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
     * A draw's training: its load above the training load trains the channel, and the share of the reserve it drew
     * trains capacity and its element's affinity.
     */
    private void train(MagicElement element, MagicDraw.Result draw) {
        outfluxTraining += MagicGrowth.outfluxTraining(draw.load());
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
     * train the channel when it takes in all it can; regenerate stamina; and keep the client told.
     */
    void tick() {
        if (player == null || player.worldObj == null || player.worldObj.isRemote) return;
        if (player.ticksExisted % 20 == 0) MagicEnvironment.weigh(player, pressure, this);
        double pressing = totalPressure() / 20, influx = getInflux();
        if (reserve < capacity && pressing > 0) {
            reserve = Math.min(capacity, reserve + Math.min(pressing, influx) / MagicKnobsConfig.reserve);
            markDirty();
        }
        double over = MagicDraw.overpressure(pressing, influx);
        if (pressing >= influx && (reserve < capacity || over > 0)) influxTraining += 1 + over;
        if (over > 0) {
            pauseRegen();
            MagicChanneling.strain(player, over * MagicConfig.overpressureStamina * MagicKnobsConfig.staminaCost / 20);
        } else if (regenPause > 0) regenPause--;
        else if (stamina < maxStamina) {
            stamina = Math.min(maxStamina, stamina + MagicConfig.staminaRegenPerSecond / 20);
            markDirty();
        }
        if (syncCooldown > 0) syncCooldown--;
        if (dirty && syncCooldown == 0 && player instanceof EntityPlayerMP owner) {
            UralteZauberNetwork.syncMagicStats(owner);
            dirty = false;
            syncCooldown = SYNC_INTERVAL;
        }
    }

    // Growth

    /** A night slept through: stamina returns, and the day's training settles into growth, which the mage is told. */
    public void sleptThroughTheNight() {
        stamina = maxStamina;
        List<IChatComponent> grown = settle();
        if (!grown.isEmpty() && player != null) {
            IChatComponent message = new ChatComponentTranslation("message.uraltezauber.growth");
            for (int i = 0; i < grown.size(); i++) message.appendSibling(new ChatComponentText(i == 0 ? " " : ", "))
                .appendSibling(grown.get(i));
            player.addChatMessage(message);
        }
        markDirty();
    }

    /**
     * Settles the day's training into growth, each stat a share of the way towards its ceiling, and clears it.
     * Pushing out trains outflux, and influx a little; taking in trains influx, and outflux a little. Returns a line
     * for each stat that grew.
     */
    public List<IChatComponent> settle() {
        List<IChatComponent> grown = new ArrayList<>();
        double share = MagicProgressionConfig.nightlyShare, cross = MagicProgressionConfig.crossTraining;
        double pushed = outfluxTraining / MagicProgressionConfig.outfluxTrainingPerDay,
            takenIn = influxTraining / MagicProgressionConfig.influxTrainingPerDay;
        double before = getOutflux();
        setOutflux(MagicGrowth.grow(before, outfluxCeiling(), pushed + cross * takenIn, share));
        note(grown, new ChatComponentTranslation("uraltezauber.stat.outflux"), before, getOutflux());
        before = getInflux();
        setInflux(MagicGrowth.grow(before, influxCeiling(), takenIn + cross * pushed, share));
        note(grown, new ChatComponentTranslation("uraltezauber.stat.influx"), before, getInflux());
        before = getCapacity();
        setCapacity(
            MagicGrowth
                .grow(before, reserveCeiling(), reserveTraining / MagicProgressionConfig.reserveTrainingPerDay, share));
        note(grown, new ChatComponentTranslation("uraltezauber.stat.reserve"), before, getCapacity());
        for (MagicElement element : MagicElement.values()) {
            if (!element.playable()) continue;
            int e = element.ordinal();
            before = affinity[e];
            affinity[e] = MagicGrowth.grow(
                affinity[e],
                affinityCeiling(element),
                affinityTraining[e] / MagicProgressionConfig.affinityTrainingPerDay,
                share);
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

    private static void note(List<IChatComponent> grown, IChatComponent stat, double before, double after) {
        if (after - before < 1.0E-3) return;
        grown.add(
            stat.appendSibling(
                new ChatComponentText(String.format(Locale.ROOT, " %s → %s", number(before), number(after)))));
    }

    private static String number(double value) {
        return value >= 100 ? String.format(Locale.ROOT, "%.0f", value)
            : value >= 10 ? String.format(Locale.ROOT, "%.1f", value) : String.format(Locale.ROOT, "%.2f", value);
    }

    private void clearTraining() {
        outfluxTraining = influxTraining = reserveTraining = 0;
        Arrays.fill(affinityTraining, 0);
    }

    /**
     * A stage breakthrough: the next stage's ceilings open, and its foci lean the mage. A Projective focus raises
     * their outflux ceilings and lowers their influx ceilings, a Receptive one the other way about, a Reservoir deepens
     * every reserve ceiling, and the element focus pulls their centre on the globe.
     * Returns false, changing nothing, for a master, or for Nebel.
     */
    public boolean breakThrough(Focus focus, MagicElement element) {
        if (stage >= MagicGrowth.STAGES - 1 || focus == null || element == null || !element.playable()) return false;
        stage++;
        switch (focus) {
            case PROJECTIVE -> projective++;
            case RECEPTIVE -> receptive++;
            case RESERVOIR -> reservoirs++;
        }
        foci[element.ordinal()]++;
        markDirty();
        return true;
    }

    /** The channel focus a breakthrough leans a mage towards. */
    public enum Focus {

        PROJECTIVE,
        RECEPTIVE,
        RESERVOIR;

        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        public static Focus fromName(String name) {
            String key = name.trim()
                .toLowerCase(Locale.ROOT);
            for (Focus focus : values()) if (focus.getSerializedName()
                .equals(key)) return focus;
            return null;
        }
    }

    // Stages and ceilings

    public int getStage() {
        return stage;
    }

    public void setStage(int value) {
        stage = MagicGrowth.clampStage(value);
        markDirty();
    }

    public int getReservoirs() {
        return reservoirs;
    }

    public int getFoci(MagicElement element) {
        return foci[element.ordinal()];
    }

    public int getProjective() {
        return projective;
    }

    public int getReceptive() {
        return receptive;
    }

    /** Clears the foci of every breakthrough, leaving the stage as it is: for tuning. */
    public void clearFoci() {
        Arrays.fill(foci, 0);
        reservoirs = projective = receptive = 0;
        markDirty();
    }

    public double outfluxCeiling() {
        return MagicGrowth.outfluxCeiling(stage, projective, receptive);
    }

    public double influxCeiling() {
        return MagicGrowth.influxCeiling(stage, projective, receptive);
    }

    public double reserveCeiling() {
        return MagicGrowth.reserveCeiling(stage, reservoirs);
    }

    public double affinityCeiling(MagicElement element) {
        return MagicGrowth.affinityCeiling(stage, element, foci);
    }

    public double getOutfluxTraining() {
        return outfluxTraining;
    }

    public double getInfluxTraining() {
        return influxTraining;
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
        public int stage, projective, receptive, reservoirs;
        public final double[] affinity = new double[ELEMENTS], pressure = new double[ELEMENTS];
        public final int[] foci = new int[ELEMENTS];
        public double outfluxTraining, influxTraining, reserveTraining;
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
        snapshot.stage = stage;
        snapshot.projective = projective;
        snapshot.receptive = receptive;
        snapshot.reservoirs = reservoirs;
        System.arraycopy(affinity, 0, snapshot.affinity, 0, ELEMENTS);
        System.arraycopy(foci, 0, snapshot.foci, 0, ELEMENTS);
        System.arraycopy(pressure, 0, snapshot.pressure, 0, ELEMENTS);
        snapshot.outfluxTraining = outfluxTraining;
        snapshot.influxTraining = influxTraining;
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
        stage = snapshot.stage;
        projective = snapshot.projective;
        receptive = snapshot.receptive;
        reservoirs = snapshot.reservoirs;
        System.arraycopy(snapshot.affinity, 0, affinity, 0, ELEMENTS);
        System.arraycopy(snapshot.foci, 0, foci, 0, ELEMENTS);
        System.arraycopy(snapshot.pressure, 0, pressure, 0, ELEMENTS);
        outfluxTraining = snapshot.outfluxTraining;
        influxTraining = snapshot.influxTraining;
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
        capacity = Math.max(1, finite(value, MagicStage.NOVICE.capacity())) / MagicKnobsConfig.reserve;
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
        outflux = Math.max(0.01, finite(value, MagicStage.NOVICE.outflux())) / MagicKnobsConfig.outflux;
        markDirty();
    }

    /** The most mana a tick this mage can take in. */
    public double getInflux() {
        return influx * MagicKnobsConfig.influx;
    }

    public void setInflux(double value) {
        influx = Math.max(0.001, finite(value, MagicStage.NOVICE.influx())) / MagicKnobsConfig.influx;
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
