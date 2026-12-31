package industries.angelic.uraltezauber.common.magic;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.entity.living.LivingDeathEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.common.compat.hand.CastingHand;
import industries.angelic.uraltezauber.common.compat.hand.PlayerHandCompat;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;

/**
 * The spells each player keeps standing: a ring of fire, minions, a conjured sword, a ward. Whatever a sustained cast
 * makes is one of its parts, claimed as it is made. Once a second the player pays every cast's upkeep together; when
 * the reserve can't cover them all, they all fade at once. A sneaking cast lets one go, and a new cast replaces it.
 */
public final class SustainedCasts {

    public static final SustainedCasts INSTANCE = new SustainedCasts();

    /** Ticks between upkeeps. */
    public static final int INTERVAL = 20;
    /**
     * How long a sustained effect is given at a time; it is topped up as it is paid for. The longest an effect packet
     * carries, which a client shows as "**:**", for an effect with no end.
     */
    public static final int SUSTAINED_TICKS = Short.MAX_VALUE;

    /** Something a sustained cast made, which stands while the cast is paid for. */
    public interface Part {

        /** Whether it still stands; a cast whose parts have all gone ends by itself. */
        boolean stands();

        /** Lets it go, quietly: it fades or vanishes. */
        void release();

        /** Whether its caster is near enough to hold it. */
        default boolean inReach(EntityPlayer caster) {
            return true;
        }

        /** Puts off its own end, for a part whose lifetime runs out on its own. */
        default void refresh() {}

        /**
         * Steps aside for a cast replacing it, which may yet fail: a buff comes off, so that the new one is laid on
         * fresh rather than merged with it. Let go after it, it leaves the new one be.
         */
        default void suspend() {}

        /** Comes back after a cast that would have replaced it failed. */
        default void resume() {}

        /** What it stands for, so that it can be found again: the entity, say. */
        default Object subject() {
            return null;
        }

        /**
         * Whether it was placed in the world, as a ring of fire or a light is, rather than carried, worn or following
         * its caster: its caster lets it go by looking at it.
         */
        default boolean placed() {
            return false;
        }

        /** What shows it in the world, an entity or a tile entity, that its caster can look at to let it go. */
        default Object shown() {
            return null;
        }
    }

    /** What came of a sneaking cast that would let the selected spell go. */
    public enum Dispel {
        /** Nothing of that spell stands. */
        NONE,
        /** It placed something in the world, which goes when its caster looks at it instead. */
        PLACED,
        /** It was let go. */
        DONE
    }

    private static final class Cast {

        private final ResourceLocation spell;
        private double upkeep;
        private final SpellElement element;
        /** Paid by the part itself, as a Forcefield pays for its own field: here only to be shown and let go. */
        private final boolean paysItself;
        private final List<Part> parts = new ArrayList<>();
        private int credit;

        private Cast(ResourceLocation spell, double upkeep, SpellElement element, boolean paysItself) {
            this.spell = spell;
            this.upkeep = upkeep;
            this.element = element;
            this.paysItself = paysItself;
        }

        private void release() {
            for (Part part : parts) part.release();
            parts.clear();
        }
    }

    /** What a player keeps standing, as the indicator shows it, and where it shows in the caster's world. */
    public static final class Entry {

        private static final int[] NONE = new int[0];

        public final ResourceLocation spell;
        public final double upkeep;
        /** The entities and blocks, as x, y, z, it placed in the world: they go when their caster looks at them. */
        public final int[] placedEntities, placedBlocks;
        /** The entities that follow its caster, as minions do: they go when looked at, or with their spell selected. */
        public final int[] followers;

        public Entry(ResourceLocation spell, double upkeep) {
            this(spell, upkeep, NONE, NONE, NONE);
        }

        public Entry(ResourceLocation spell, double upkeep, int[] placedEntities, int[] placedBlocks, int[] followers) {
            this.spell = spell;
            this.upkeep = upkeep;
            this.placedEntities = placedEntities;
            this.placedBlocks = placedBlocks;
            this.followers = followers;
        }

        /** Whether it placed anything in the world, so that it goes only when looked at. */
        public boolean placed() {
            return placedEntities.length > 0 || placedBlocks.length > 0;
        }
    }

    private static final Map<UUID, List<Cast>> CASTS = new HashMap<>();
    private static final ThreadLocal<Cast> RAISING = new ThreadLocal<>();
    private static final ThreadLocal<EntityPlayerMP> RAISER = new ThreadLocal<>();

    /**
     * Carries out a sustained cast: what {@code cast} makes stands while the caster pays {@code upkeep} mana a second.
     * Returns whether the cast was carried out.
     */
    public static boolean raise(EntityPlayerMP caster, ResourceLocation spell, double upkeep, SpellElement element,
        BooleanSupplier cast) {
        return raise(caster, spell, () -> upkeep, element, cast);
    }

    /**
     * As {@link #raise(EntityPlayerMP, ResourceLocation, double, SpellElement, BooleanSupplier)}, its upkeep known once
     * the cast is done.
     */
    public static boolean raise(EntityPlayerMP caster, ResourceLocation spell, java.util.function.DoubleSupplier upkeep,
        SpellElement element, BooleanSupplier cast) {
        Cast raising = new Cast(spell, 0, element, false);
        Cast previous = RAISING.get();
        EntityPlayerMP previousRaiser = RAISER.get();
        // The cast it would replace steps aside, and stands again if this one comes to nothing
        Cast replaced = find(caster.getUniqueID(), spell);
        if (replaced != null) for (Part part : replaced.parts) part.suspend();
        RAISING.set(raising);
        RAISER.set(caster);
        boolean done;
        try {
            done = cast.getAsBoolean();
        } finally {
            RAISING.set(previous);
            RAISER.set(previousRaiser);
            if (previous == null) {
                RAISING.remove();
                RAISER.remove();
            }
        }
        if (done && !raising.parts.isEmpty()) {
            raising.upkeep = upkeep.getAsDouble();
            add(caster, raising);
        } else {
            raising.release();
            if (replaced != null) for (Part part : replaced.parts) part.resume();
        }
        return done;
    }

    /**
     * Holds a part a cast paying for itself made, such as a Forcefield's field, so that it shows and goes with the
     * rest.
     */
    public static void holdSelfPaying(EntityPlayerMP caster, ResourceLocation spell, double upkeep,
        SpellElement element, Part part) {
        Cast cast = new Cast(spell, upkeep, element, true);
        cast.parts.add(part);
        add(caster, cast);
    }

    private static Cast find(UUID player, ResourceLocation spell) {
        List<Cast> casts = CASTS.get(player);
        if (casts != null) for (Cast cast : casts) if (cast.spell.equals(spell)) return cast;
        return null;
    }

    private static void add(EntityPlayerMP caster, Cast cast) {
        List<Cast> casts = CASTS.computeIfAbsent(caster.getUniqueID(), id -> new ArrayList<>());
        // One of each spell: a new one replaces the old
        for (Iterator<Cast> it = casts.iterator(); it.hasNext();) {
            Cast old = it.next();
            if (old.spell.equals(cast.spell)) {
                old.release();
                it.remove();
            }
        }
        casts.add(cast);
        sync(caster);
    }

    /**
     * Claims a part for the sustained cast being raised, if there is one and {@code owner} is its caster. Returns
     * whether it was claimed: the part should then last as long as it is paid for.
     */
    public static boolean claim(UUID owner, Part part) {
        Cast raising = RAISING.get();
        if (raising == null || owner == null
            || !owner.equals(
                RAISER.get()
                    .getUniqueID()))
            return false;
        raising.parts.add(part);
        return true;
    }

    /** Claims a part for the sustained cast being raised, whoever it belongs to, such as a buff on an ally. */
    public static boolean claimAny(Part part) {
        Cast raising = RAISING.get();
        if (raising == null) return false;
        raising.parts.add(part);
        return true;
    }

    /** The caster of the sustained cast being raised, or {@code null}. */
    public static EntityPlayerMP raisingPlayer() {
        return RAISING.get() == null ? null : RAISER.get();
    }

    /** The spell of the sustained cast being raised, or {@code null}. */
    public static ResourceLocation raisingSpell() {
        Cast raising = RAISING.get();
        return raising == null ? null : raising.spell;
    }

    /**
     * Whether this player is raising a new cast of this spell just now, which replaces theirs once it stands: what
     * the old one made should not stand in its way.
     */
    public static boolean replacing(UUID player, ResourceLocation spell) {
        Cast raising = RAISING.get();
        return raising != null && player != null
            && raising.spell.equals(spell)
            && player.equals(
                RAISER.get()
                    .getUniqueID());
    }

    private static Cast holding(UUID player, Object subject) {
        List<Cast> casts = CASTS.get(player);
        if (casts == null) return null;
        for (Cast cast : casts) for (Part part : cast.parts) if (part.subject() == subject) return cast;
        return null;
    }

    /** Whether one of this player's sustained casts holds a part standing for {@code subject}. */
    public static boolean holds(UUID player, Object subject) {
        return holding(player, subject) != null;
    }

    /** Joins a later spawn to its parent's cast, so both share the same upkeep and dismissal. */
    public static void join(UUID player, Object parent, Part child) {
        Cast cast = holding(player, parent);
        if (cast != null) cast.parts.add(child);
    }

    /** Covers {@code ticks} of the upkeep of the cast holding {@code subject}, so that its caster doesn't pay them. */
    public static void credit(UUID player, Object subject, int ticks) {
        Cast cast = holding(player, subject);
        if (cast != null && ticks > 0) cast.credit = (int) Math.min(Integer.MAX_VALUE, (long) cast.credit + ticks);
    }

    /** Lets the player's cast of this spell go; returns whether there was one. */
    public static boolean release(EntityPlayer player, ResourceLocation spell, String reason) {
        List<Cast> casts = CASTS.get(player.getUniqueID());
        if (casts == null) return false;
        for (Iterator<Cast> it = casts.iterator(); it.hasNext();) {
            Cast cast = it.next();
            if (!cast.spell.equals(spell)) continue;
            it.remove();
            cast.release();
            tell(player, reason);
            sync(player);
            return true;
        }
        return false;
    }

    /**
     * Lets the player's cast of this spell go, as a sneaking cast with it selected does: a conjured sword, a buff or
     * minions. One that placed something in the world goes only when the player looks at it.
     */
    public static Dispel dispel(EntityPlayer player, ResourceLocation spell) {
        List<Cast> casts = CASTS.get(player.getUniqueID());
        if (casts != null) for (Cast cast : casts) {
            if (!cast.spell.equals(spell)) continue;
            for (Part part : cast.parts) if (part.placed() && part.stands()) return Dispel.PLACED;
            release(player, spell, null);
            return Dispel.DONE;
        }
        return Dispel.NONE;
    }

    /** How far off a spell the player looks at may stand, for the server to believe it. */
    private static final double LOOK_RANGE = 64;

    /**
     * Lets go the player's cast that {@code target}, an entity or a tile entity they looked at and clicked, stands for,
     * with any wand in hand and any spell selected. Returns whether it went.
     */
    public static boolean dispelLooked(EntityPlayer player, Object target) {
        if (!player.isEntityAlive() || !holdsWand(player)) return false;
        double distance;
        if (target instanceof Entity entity && entity.worldObj == player.worldObj)
            distance = player.getDistanceSqToEntity(entity);
        else if (target instanceof TileEntity tile && tile.getWorldObj() == player.worldObj)
            distance = player.getDistanceSq(tile.xCoord + .5, tile.yCoord + .5, tile.zCoord + .5);
        else return false;
        if (distance > LOOK_RANGE * LOOK_RANGE || !dispelShown(player, target)) return false;
        player.swingItem();
        return true;
    }

    private static boolean holdsWand(EntityPlayer player) {
        for (CastingHand hand : CastingHand.values())
            if (PlayerHandCompat.getItem(player, hand) != null && PlayerHandCompat.getItem(player, hand)
                .getItem() instanceof WandItem) return true;
        return false;
    }

    /** Lets go the player's cast that {@code shown}, an entity or a tile entity they looked at, stands for. */
    public static boolean dispelShown(EntityPlayer player, Object shown) {
        List<Cast> casts = CASTS.get(player.getUniqueID());
        if (casts == null || shown == null) return false;
        for (Cast cast : casts) for (Part part : cast.parts)
            if (part.shown() == shown && part.stands()) return release(player, cast.spell, null);
        return false;
    }

    /** Vanilla merges effects of the same kind. Keep the strongest one still held by another cast. */
    static int retainedAmplifier(EntityLivingBase target, int potion) {
        int amplifier = -1;
        for (List<Cast> casts : CASTS.values())
            for (Cast cast : casts) for (Part part : cast.parts) if (part instanceof SustainedParts.EffectPart effect)
                amplifier = Math.max(amplifier, effect.amplifierOn(target, potion));
        return amplifier;
    }

    /** Lets everything the player keeps standing go at once. */
    public static void releaseAll(EntityPlayer player, String reason) {
        List<Cast> casts = CASTS.remove(player.getUniqueID());
        if (casts == null || casts.isEmpty()) return;
        for (Cast cast : casts) cast.release();
        tell(player, reason);
        sync(player);
    }

    /** What the player keeps standing, and what each costs a second. */
    public static List<Entry> active(UUID player) {
        List<Entry> entries = new ArrayList<>();
        List<Cast> casts = CASTS.get(player);
        if (casts != null) for (Cast cast : casts) entries.add(new Entry(cast.spell, cast.upkeep));
        return entries;
    }

    /** What the player keeps standing, with what shows each in their world, for their client. */
    static List<Entry> shown(EntityPlayer player) {
        List<Entry> entries = new ArrayList<>();
        List<Cast> casts = CASTS.get(player.getUniqueID());
        if (casts != null) for (Cast cast : casts) {
            List<Integer> placedEntities = new ArrayList<>(), placedBlocks = new ArrayList<>(),
                followers = new ArrayList<>();
            for (Part part : cast.parts) {
                Object shown = part.shown();
                boolean placed = part.placed();
                if (shown instanceof Entity entity && entity.worldObj == player.worldObj)
                    (placed ? placedEntities : followers).add(entity.getEntityId());
                else if (shown instanceof TileEntity tile && placed && tile.getWorldObj() == player.worldObj) {
                    placedBlocks.add(tile.xCoord);
                    placedBlocks.add(tile.yCoord);
                    placedBlocks.add(tile.zCoord);
                }
            }
            entries.add(new Entry(cast.spell, cast.upkeep, ints(placedEntities), ints(placedBlocks), ints(followers)));
        }
        return entries;
    }

    private static int[] ints(List<Integer> values) {
        int[] array = new int[values.size()];
        for (int i = 0; i < array.length; i++) array[i] = values.get(i);
        return array;
    }

    /** Pays the player's upkeeps, letting go what has gone or gone out of reach, and all of it if they can't pay. */
    static void upkeep(EntityPlayerMP player) {
        List<Cast> casts = CASTS.get(player.getUniqueID());
        if (casts == null) return;
        boolean changed = false;
        for (Iterator<Cast> it = casts.iterator(); it.hasNext();) {
            Cast cast = it.next();
            cast.parts.removeIf(part -> !part.stands());
            if (cast.parts.isEmpty()) {
                it.remove();
                changed = true;
                continue;
            }
            // Let go once none of what it made is within the caster's reach
            boolean reached = false;
            for (Part part : cast.parts) reached |= part.inReach(player);
            if (!reached) {
                it.remove();
                cast.release();
                tell(player, "message.uraltezauber.sustained.too_far");
                changed = true;
            }
        }
        if (casts.isEmpty()) CASTS.remove(player.getUniqueID());
        double total = 0;
        for (Cast cast : casts) if (cast.paysItself || cast.credit < INTERVAL) total += cast.upkeep;
        if (total > 0 && MagicStats.getOrCreate(player)
            .getReserve() < total) {
            releaseAll(player, "message.uraltezauber.sustained.no_mana");
            return;
        }
        for (Cast cast : casts) {
            if (cast.paysItself) continue;
            if (cast.credit >= INTERVAL) {
                cast.credit -= INTERVAL;
            } else if (!MagicChanneling.upkeep(player, cast.element, cast.upkeep, INTERVAL, cast.spell + " upkeep")) {
                releaseAll(player, "message.uraltezauber.sustained.no_mana");
                return;
            }
            for (Part part : cast.parts) part.refresh();
        }
        if (changed) sync(player);
    }

    private static void tell(EntityPlayer player, String reason) {
        if (reason != null && player instanceof EntityPlayerMP mp) UralteZauberNetwork.sendStatusMessage(mp, reason);
    }

    private static void sync(EntityPlayer player) {
        if (player instanceof EntityPlayerMP mp && mp.playerNetServerHandler != null)
            UralteZauberNetwork.sendSustainedCasts(mp, shown(player));
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof EntityPlayerMP player
            && player.ticksExisted % INTERVAL == 0) upkeep(player);
    }

    /** Nothing is sustained for a player who has just come in: what was, they no longer pay for. */
    @SubscribeEvent
    public void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        SustainedParts.dismissItems(event.player);
    }

    /** What shows in the world the player has gone to. */
    @SubscribeEvent
    public void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (CASTS.containsKey(event.player.getUniqueID())) sync(event.player);
    }

    @SubscribeEvent
    public void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        releaseAll(event.player, null);
    }

    @SubscribeEvent
    public void onDeath(LivingDeathEvent event) {
        if (!event.entityLiving.worldObj.isRemote && event.entityLiving instanceof EntityPlayer player)
            releaseAll(player, null);
    }

    /** Forgets every cast, when the server stops. */
    public static void clear() {
        CASTS.clear();
    }

    private SustainedCasts() {}
}
