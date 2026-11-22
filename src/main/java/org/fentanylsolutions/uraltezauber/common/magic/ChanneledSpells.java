package org.fentanylsolutions.uraltezauber.common.magic;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.ChannelDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.SpellSnapshot;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

/** The spells cast from the caster's own reserve and shaped as they are cast. Every other spell uses wand mana. */
public final class ChanneledSpells {

    /** The spells whose rules are their own, beyond what spell data can say. */
    private static final Map<ResourceLocation, ChannelProfile> PROFILES = new HashMap<>();
    /** The spells their data channels, built afresh for each load of the spell data. */
    private static final Map<ResourceLocation, ChannelProfile> FROM_DATA = new HashMap<>();
    private static SpellSnapshot built;

    static {
        PROFILES.put(SpellIds.TELEKINESIS, new TelekinesisChannel());
        PROFILES.put(SpellIds.FIREBALL, new FireballChannel());
        PROFILES.put(SpellIds.FORCEFIELD, new ForcefieldChannel());
    }

    /** The spell's channel profile, or {@code null} when it is cast from wand mana. */
    public static ChannelProfile get(ResourceLocation spellId) {
        if (spellId == null) return null;
        ChannelProfile own = PROFILES.get(spellId);
        return own != null ? own : fromData().get(spellId);
    }

    private static synchronized Map<ResourceLocation, ChannelProfile> fromData() {
        if (!SpellDataManager.loaded()) return FROM_DATA;
        SpellSnapshot snapshot = SpellDataManager.current();
        if (snapshot != built) {
            FROM_DATA.clear();
            for (SpellDefinition definition : snapshot.values()) {
                if (definition.getChannel() != null && !PROFILES.containsKey(definition.getId()))
                    FROM_DATA.put(definition.getId(), new DataChannel(definition));
            }
            built = snapshot;
            for (String problem : unknownStatuses())
                UralteZauber.LOG.warn("Spell data names a status no potion has: {}", problem);
        }
        return FROM_DATA;
    }

    /**
     * What in the spell data names a status no potion has: each growth's status and each backfire's potion. Logged as
     * the data loads, so a pack's mistake shows.
     */
    public static List<String> unknownStatuses() {
        List<String> unknown = new ArrayList<>();
        if (!SpellDataManager.loaded()) return unknown;
        for (SpellDefinition definition : SpellDataManager.current()
            .values()) {
            ChannelDefinition channel = definition.getChannel();
            if (channel == null) continue;
            for (ChannelDefinition.Growth growth : channel.getGrows())
                if (growth.getStatus() != null && ChannelBackfires.potion(growth.getStatus()) == null)
                    unknown.add(definition.getId() + " grows " + growth.getProperty() + " of " + growth.getStatus());
            ChannelDefinition.Backfire backfire = channel.getBackfire();
            if (backfire != null && "status".equals(backfire.getKind())
                && ChannelBackfires.potion(backfire.string("potion")) == null)
                unknown.add(definition.getId() + " backfires with " + backfire.string("potion"));
        }
        return unknown;
    }

    public static boolean isChanneled(ResourceLocation spellId) {
        return get(spellId) != null;
    }

    /**
     * Whether the player's outflux for the spell's element reaches its weakest shape: whether they can cast it at all.
     * Any spell cast from wand mana can be.
     */
    public static boolean canForm(EntityPlayer player, ResourceLocation spellId) {
        ChannelProfile profile = get(spellId);
        MagicStats stats = MagicStats.get(player);
        SpellDefinition definition = SpellDataManager.current()
            .get(spellId);
        return profile == null || stats == null
            || definition == null
            || stats.canChannel(profile, 0, definition.getElement());
    }

    private ChanneledSpells() {}
}
