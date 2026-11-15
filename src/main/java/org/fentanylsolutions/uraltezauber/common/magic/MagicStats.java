package org.fentanylsolutions.uraltezauber.common.magic;

import java.util.Arrays;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.IExtendedEntityProperties;
import net.minecraftforge.common.util.Constants.NBT;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.config.MagicConfig;

/**
 * A mage's own magic: one reserve of mana, the throughput to channel it out and to take it in (in mana a tick), and
 * for each element an affinity (how little mana its spells need) and a flow (how much wider than usual it can be
 * channelled out); an efficiency over all affinities; and the stamina and mental health that drawing wears down. The
 * server owns it; the client holds the copy its owner was last sent.
 */
public final class MagicStats implements IExtendedEntityProperties {

    public static final String IDENTIFIER = UralteZauber.MODID + ":magic";
    public static final int DATA_VERSION = 2;
    static final String NBT_KEY = "UralteZauberMagic";
    private static final int ELEMENTS = SpellElement.values().length;
    private static final int SYNC_INTERVAL = 5;

    private final double[] affinity = new double[ELEMENTS];
    /** How many times the usual outflow each element can be channelled out at. */
    private final double[] flow = new double[ELEMENTS];
    /** Mana a second each element presses into the mage where they stand, after affinity. */
    private final double[] pressure = new double[ELEMENTS];
    private double capacity, reserve, outflow, inflow, efficiency, stamina, mental;
    private double maxStamina, maxMental;
    private int regenPause;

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

    /** Back to a new player's values: everything neutral, everything full. */
    public void reset() {
        Arrays.fill(affinity, 1);
        Arrays.fill(flow, 1);
        Arrays.fill(pressure, 0);
        capacity = MagicConfig.startingReserve;
        reserve = capacity;
        outflow = MagicConfig.startingOutflow;
        inflow = MagicConfig.startingInflow;
        efficiency = 1;
        maxStamina = MagicConfig.maxStamina;
        maxMental = MagicConfig.maxMentalHealth;
        stamina = maxStamina;
        mental = maxMental;
        regenPause = 0;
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
        nbt.setDouble("outflow", outflow);
        nbt.setDouble("inflow", inflow);
        nbt.setDouble("efficiency", efficiency);
        nbt.setDouble("stamina", stamina);
        nbt.setDouble("mental", mental);
        NBTTagCompound affinities = new NBTTagCompound();
        for (SpellElement element : SpellElement.values())
            affinities.setDouble(element.getSerializedName(), affinity[element.ordinal()]);
        nbt.setTag("affinity", affinities);
        NBTTagCompound flows = new NBTTagCompound();
        for (SpellElement element : SpellElement.values())
            flows.setDouble(element.getSerializedName(), flow[element.ordinal()]);
        nbt.setTag("flow", flows);
        compound.setTag(NBT_KEY, nbt);
    }

    @Override
    public void loadNBTData(NBTTagCompound compound) {
        reset();
        if (!compound.hasKey(NBT_KEY, NBT.TAG_COMPOUND)) return;
        NBTTagCompound nbt = compound.getCompoundTag(NBT_KEY);
        int version = nbt.getInteger("version");
        if (version > DATA_VERSION) return;
        setCapacity(nbt.getDouble("capacity"));
        setEfficiency(nbt.getDouble("efficiency"));
        setReserve(nbt.getDouble("reserve"));
        setStamina(nbt.getDouble("stamina"));
        setMental(nbt.getDouble("mental"));
        NBTTagCompound affinities = nbt.getCompoundTag("affinity");
        for (SpellElement element : SpellElement.values()) if (affinities.hasKey(element.getSerializedName()))
            setAffinity(element, affinities.getDouble(element.getSerializedName()));
        // Before version 2, throughput was a single draw's limit
        if (version < 2) return;
        setOutflow(nbt.getDouble("outflow"));
        setInflow(nbt.getDouble("inflow"));
        NBTTagCompound flows = nbt.getCompoundTag("flow");
        for (SpellElement element : SpellElement.values()) if (flows.hasKey(element.getSerializedName()))
            setFlow(element, flows.getDouble(element.getSerializedName()));
    }

    /** Respawning keeps what the mage is and their state of mind, but not the mana or exhaustion of their death. */
    public void copyFrom(MagicStats original, boolean death) {
        System.arraycopy(original.affinity, 0, affinity, 0, ELEMENTS);
        System.arraycopy(original.flow, 0, flow, 0, ELEMENTS);
        capacity = original.capacity;
        outflow = original.outflow;
        inflow = original.inflow;
        efficiency = original.efficiency;
        mental = original.mental;
        reserve = death ? 0 : original.reserve;
        stamina = death ? maxStamina : original.stamina;
        watching = original.watching;
        markDirty();
    }

    // Effective values

    /** An element's affinity times efficiency: what scales the cost, pressure and stability of its spells. */
    public double effectiveAffinity(SpellElement element) {
        return Math.max(MagicDraw.MIN_AFFINITY, affinity[element.ordinal()] * efficiency);
    }

    public double mentalMultiplier() {
        return MagicDraw.mentalMultiplier(mental, maxMental, MagicConfig.mentalStrain);
    }

    /** The chance a spell of this element, with this instability and strain, misfires for this mage now. */
    public double instability(double base, double strain, SpellElement element) {
        return MagicDraw.instability(
            base * MagicConfig.instabilityScale,
            strain * MagicConfig.instabilityPerStrain,
            mentalMultiplier(),
            effectiveAffinity(element));
    }

    /** The chance this cast misfires: the harder it pushes against the mage's outflow, the likelier. */
    public double castInstability(ChannelProfile profile, SpellElement element, MagicDraw.Result draw) {
        return instability(profile.instability(), draw.load() * draw.load(), element);
    }

    /** Mana a tick this mage can channel out spells of an element: their outflow, widened by its flow. */
    public double outflow(SpellElement element) {
        return outflow * flow[element.ordinal()];
    }

    /** What casting {@code baseCost} of an element over {@code ticks} would do now, without doing it. */
    public MagicDraw.Result preview(SpellElement element, double baseCost, int ticks) {
        return MagicDraw.cast(
            baseCost,
            effectiveAffinity(element),
            reserve,
            outflow(element),
            ticks,
            mentalMultiplier(),
            exertion());
    }

    /** What casting a channelled spell in this shape would do now. */
    public MagicDraw.Result preview(ChannelProfile profile, int[] steps, SpellElement element) {
        return preview(element, profile.baseCost(steps), profile.formationTicks());
    }

    /** What meeting a blow of {@code force} would do now. */
    public MagicDraw.Result previewBlock(SpellElement element, double force) {
        return MagicDraw.block(
            force,
            effectiveAffinity(element),
            reserve,
            outflow(element),
            mentalMultiplier(),
            exertion(),
            org.fentanylsolutions.uraltezauber.config.ForcefieldConfig.shatterStaminaPerMana);
    }

    /** Stamina a cast spread over {@code ticks} at this load would cost this mage now. */
    public double staminaFor(double load, int ticks) {
        return Math.max(1, ticks) * MagicDraw.exertion(load, exertion()) * mentalMultiplier();
    }

    /** Mana a tick a spell in this shape needs this mage to channel out. */
    public double flowOf(ChannelProfile profile, int[] steps, SpellElement element) {
        return MagicDraw.need(profile.baseCost(steps), effectiveAffinity(element)) / profile.formationTicks();
    }

    /**
     * Whether this mage can channel enough to cast the spell at all, in its weakest form. There are no tiers, only
     * this.
     */
    public boolean canForm(ChannelProfile profile, SpellElement element) {
        return flowOf(profile, profile.weakest(), element) <= outflow(element) * (1 + 1.0E-9);
    }

    private static MagicDraw.Exertion exertion() {
        return new MagicDraw.Exertion(
            MagicConfig.exertionAtFullOutflow,
            MagicConfig.exertionPerExtraOutflow,
            MagicConfig.exertionLinearShare);
    }

    // Changes made by drawing

    /**
     * Takes a draw's covered mana from the reserve and its drain from stamina, and pauses stamina regeneration unless
     * it is upkeep. Returns any stamina the drain could not take.
     */
    double take(MagicDraw.Result draw, String label, boolean pausesRegen) {
        reserve = Math.max(0, reserve - draw.covered());
        if (pausesRegen) regenPause = (int) Math.round(MagicConfig.staminaRegenDelay * 20);
        lastDraw = draw;
        lastDrawLabel = label;
        double unpaid = drainStamina(draw.staminaDrain());
        markDirty();
        return unpaid;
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

    public void loseMental(double amount) {
        if (amount <= 0) return;
        mental = Math.max(0, mental - amount);
        markDirty();
    }

    public void gainMental(double amount) {
        if (amount <= 0) return;
        mental = Math.min(maxMental, mental + amount);
        markDirty();
    }

    public void noteRoll(String roll) {
        lastRoll = roll;
        markDirty();
    }

    /**
     * One server tick: take in what the surroundings press in, up to the inflow, and suffer what presses beyond it;
     * regenerate stamina; and keep the client told.
     */
    void tick() {
        if (player == null || player.worldObj == null || player.worldObj.isRemote) return;
        if (player.ticksExisted % 20 == 0) MagicEnvironment.weigh(player, pressure, this);
        double pressing = totalPressure() / 20;
        if (reserve < capacity && pressing > 0) {
            reserve = Math.min(capacity, reserve + Math.min(pressing, inflow));
            markDirty();
        }
        double over = MagicDraw.overpressure(pressing, inflow);
        if (over > 0) {
            pauseRegen();
            MagicChanneling.strain(player, over * MagicConfig.overpressureStamina / 20);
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

    public void sleptThroughTheNight() {
        stamina = maxStamina;
        markDirty();
    }

    public void markDirty() {
        dirty = true;
    }

    /** Sends the owner the current values on the next tick, regardless of the usual pace. */
    public void syncNow() {
        dirty = true;
        syncCooldown = 0;
    }

    /** Copies a synced snapshot into this client-side copy. */
    public void receive(double capacity, double reserve, double outflow, double inflow, double efficiency,
        double[] affinity, double[] flow, double stamina, double maxStamina, double mental, double maxMental,
        boolean watching, MagicDraw.Result lastDraw, String lastDrawLabel, String lastRoll, double[] pressure) {
        this.capacity = capacity;
        this.reserve = reserve;
        this.outflow = outflow;
        this.inflow = inflow;
        this.efficiency = efficiency;
        System.arraycopy(affinity, 0, this.affinity, 0, ELEMENTS);
        System.arraycopy(flow, 0, this.flow, 0, ELEMENTS);
        this.stamina = stamina;
        this.maxStamina = maxStamina;
        this.mental = mental;
        this.maxMental = maxMental;
        this.watching = watching;
        this.lastDraw = lastDraw;
        this.lastDrawLabel = lastDrawLabel;
        this.lastRoll = lastRoll;
        System.arraycopy(pressure, 0, this.pressure, 0, ELEMENTS);
    }

    // Plain values

    public double getCapacity() {
        return capacity;
    }

    public void setCapacity(double value) {
        capacity = Math.max(1, finite(value, MagicConfig.startingReserve));
        reserve = Math.min(reserve, capacity);
        markDirty();
    }

    public double getReserve() {
        return reserve;
    }

    public void setReserve(double value) {
        reserve = Math.max(0, Math.min(capacity, finite(value, 0)));
        markDirty();
    }

    /** Mana a tick this mage can channel out. */
    public double getOutflow() {
        return outflow;
    }

    public void setOutflow(double value) {
        outflow = Math.max(0.01, finite(value, MagicConfig.startingOutflow));
        markDirty();
    }

    /** Mana a tick this mage can take in. */
    public double getInflow() {
        return inflow;
    }

    public void setInflow(double value) {
        inflow = Math.max(0.001, finite(value, MagicConfig.startingInflow));
        markDirty();
    }

    public double getEfficiency() {
        return efficiency;
    }

    public void setEfficiency(double value) {
        efficiency = Math.max(MagicDraw.MIN_AFFINITY, finite(value, 1));
        markDirty();
    }

    public double getAffinity(SpellElement element) {
        return affinity[element.ordinal()];
    }

    public void setAffinity(SpellElement element, double value) {
        affinity[element.ordinal()] = Math.max(MagicDraw.MIN_AFFINITY, finite(value, 1));
        markDirty();
    }

    public double getFlow(SpellElement element) {
        return flow[element.ordinal()];
    }

    public void setFlow(SpellElement element, double value) {
        flow[element.ordinal()] = Math.max(0.01, finite(value, 1));
        markDirty();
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

    public double getMental() {
        return mental;
    }

    public void setMental(double value) {
        mental = Math.max(0, Math.min(maxMental, finite(value, maxMental)));
        markDirty();
    }

    public double getMaxMental() {
        return maxMental;
    }

    /** Mana a second this element presses in where the mage stands, after affinity. */
    public double getPressure(SpellElement element) {
        return pressure[element.ordinal()];
    }

    /** Mana a second all elements press in where the mage stands. */
    public double totalPressure() {
        double sum = 0;
        for (double perSecond : pressure) sum += perSecond;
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
