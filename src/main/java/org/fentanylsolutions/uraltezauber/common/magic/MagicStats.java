package org.fentanylsolutions.uraltezauber.common.magic;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.common.IExtendedEntityProperties;
import net.minecraftforge.common.util.Constants.NBT;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.config.MagicConfig;

/**
 * A mage's own magic: one reserve of mana, the throughput to draw on it, an affinity for each element, an efficiency
 * over them all, and the stamina and mental health that drawing wears down. The server owns it; the client holds the
 * copy its owner was last sent.
 */
public final class MagicStats implements IExtendedEntityProperties {

    public static final String IDENTIFIER = UralteZauber.MODID + ":magic";
    public static final int DATA_VERSION = 1;
    static final String NBT_KEY = "UralteZauberMagic";
    private static final int ELEMENTS = SpellElement.values().length;
    private static final int SYNC_INTERVAL = 5;

    private final double[] affinity = new double[ELEMENTS];
    private final double[] refill = new double[ELEMENTS];
    private double capacity, reserve, throughput, efficiency, stamina, mental;
    private double maxStamina, maxMental;
    private int regenPause;
    /** The shape each channelled spell was last cast or charged with, which a tap casts again. */
    private final Map<ResourceLocation, int[]> shapes = new HashMap<>();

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
        Arrays.fill(refill, 0);
        capacity = MagicConfig.startingReserve;
        reserve = capacity;
        throughput = MagicConfig.startingThroughput;
        efficiency = 1;
        maxStamina = MagicConfig.maxStamina;
        maxMental = MagicConfig.maxMentalHealth;
        stamina = maxStamina;
        mental = maxMental;
        regenPause = 0;
        shapes.clear();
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
        nbt.setDouble("throughput", throughput);
        nbt.setDouble("efficiency", efficiency);
        nbt.setDouble("stamina", stamina);
        nbt.setDouble("mental", mental);
        NBTTagCompound affinities = new NBTTagCompound();
        for (SpellElement element : SpellElement.values())
            affinities.setDouble(element.getSerializedName(), affinity[element.ordinal()]);
        nbt.setTag("affinity", affinities);
        NBTTagCompound remembered = new NBTTagCompound();
        for (Map.Entry<ResourceLocation, int[]> shape : shapes.entrySet()) remembered.setIntArray(
            shape.getKey()
                .toString(),
            shape.getValue());
        nbt.setTag("shapes", remembered);
        compound.setTag(NBT_KEY, nbt);
    }

    @Override
    public void loadNBTData(NBTTagCompound compound) {
        reset();
        if (!compound.hasKey(NBT_KEY, NBT.TAG_COMPOUND)) return;
        NBTTagCompound nbt = compound.getCompoundTag(NBT_KEY);
        if (nbt.getInteger("version") > DATA_VERSION) return;
        setCapacity(nbt.getDouble("capacity"));
        setThroughput(nbt.getDouble("throughput"));
        setEfficiency(nbt.getDouble("efficiency"));
        setReserve(nbt.getDouble("reserve"));
        setStamina(nbt.getDouble("stamina"));
        setMental(nbt.getDouble("mental"));
        NBTTagCompound affinities = nbt.getCompoundTag("affinity");
        for (SpellElement element : SpellElement.values()) if (affinities.hasKey(element.getSerializedName()))
            setAffinity(element, affinities.getDouble(element.getSerializedName()));
        NBTTagCompound remembered = nbt.getCompoundTag("shapes");
        for (Object key : remembered.func_150296_c()) {
            ResourceLocation spell = new ResourceLocation((String) key);
            ChannelProfile profile = ChanneledSpells.get(spell);
            if (profile != null) shapes.put(spell, profile.clamp(remembered.getIntArray((String) key)));
        }
    }

    /** Respawning keeps what the mage is and their state of mind, but not the mana or exhaustion of their death. */
    public void copyFrom(MagicStats original, boolean death) {
        System.arraycopy(original.affinity, 0, affinity, 0, ELEMENTS);
        capacity = original.capacity;
        throughput = original.throughput;
        efficiency = original.efficiency;
        mental = original.mental;
        shapes.putAll(original.shapes);
        reserve = death ? 0 : original.reserve;
        stamina = death ? maxStamina : original.stamina;
        watching = original.watching;
        markDirty();
    }

    // Effective values

    /** An element's affinity times efficiency: what scales cost, throughput, refill and stability for its spells. */
    public double effectiveAffinity(SpellElement element) {
        return Math.max(MagicDraw.MIN_AFFINITY, affinity[element.ordinal()] * efficiency);
    }

    public double mentalMultiplier() {
        return MagicDraw.mentalMultiplier(mental, maxMental, MagicConfig.mentalStrain);
    }

    /** The chance a spell of this element, with this instability and shaping, misfires for this mage now. */
    public double instability(double base, double shaping, SpellElement element) {
        return MagicDraw
            .instability(base * MagicConfig.instabilityScale, shaping, mentalMultiplier(), effectiveAffinity(element));
    }

    /** What drawing {@code baseCost} of an element would do now, without doing it. */
    public MagicDraw.Result preview(SpellElement element, double baseCost) {
        return MagicDraw.compute(
            baseCost,
            effectiveAffinity(element),
            reserve,
            capacity,
            throughput,
            mentalMultiplier(),
            MagicConfig.staminaPerMana,
            MagicConfig.edgeStrain);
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

    /** One server tick: refill from the surroundings, regenerate stamina, and keep the client told. */
    void tick() {
        if (player == null || player.worldObj == null || player.worldObj.isRemote) return;
        if (player.ticksExisted % 20 == 0) MagicEnvironment.weigh(player, refill, this);
        if (reserve < capacity) {
            double sum = 0;
            for (double perSecond : refill) sum += perSecond;
            reserve = Math.min(capacity, reserve + sum / 20);
            markDirty();
        }
        if (regenPause > 0) regenPause--;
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

    // Remembered shapes

    /** The shape a tap casts this spell with: the one last used, or the spell's defaults. */
    public int[] shapeOf(ResourceLocation spell) {
        ChannelProfile profile = ChanneledSpells.get(spell);
        int[] shape = shapes.get(spell);
        if (profile == null) return new int[0];
        return shape == null ? profile.defaults() : profile.clamp(shape);
    }

    public void rememberShape(ResourceLocation spell, int[] steps) {
        ChannelProfile profile = ChanneledSpells.get(spell);
        if (profile == null) return;
        shapes.put(spell, profile.clamp(steps));
        markDirty();
    }

    public Map<ResourceLocation, int[]> getShapes() {
        return Collections.unmodifiableMap(shapes);
    }

    /** Copies a synced snapshot into this client-side copy. */
    public void receive(double capacity, double reserve, double throughput, double efficiency, double[] affinity,
        double stamina, double maxStamina, double mental, double maxMental, Map<ResourceLocation, int[]> shapes,
        boolean watching, MagicDraw.Result lastDraw, String lastDrawLabel, String lastRoll, double[] refill) {
        this.capacity = capacity;
        this.reserve = reserve;
        this.throughput = throughput;
        this.efficiency = efficiency;
        System.arraycopy(affinity, 0, this.affinity, 0, ELEMENTS);
        this.stamina = stamina;
        this.maxStamina = maxStamina;
        this.mental = mental;
        this.maxMental = maxMental;
        this.shapes.clear();
        this.shapes.putAll(shapes);
        this.watching = watching;
        this.lastDraw = lastDraw;
        this.lastDrawLabel = lastDrawLabel;
        this.lastRoll = lastRoll;
        System.arraycopy(refill, 0, this.refill, 0, ELEMENTS);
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

    public double getThroughput() {
        return throughput;
    }

    public void setThroughput(double value) {
        throughput = Math.max(1, finite(value, MagicConfig.startingThroughput));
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

    public double getRefill(SpellElement element) {
        return refill[element.ordinal()];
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
