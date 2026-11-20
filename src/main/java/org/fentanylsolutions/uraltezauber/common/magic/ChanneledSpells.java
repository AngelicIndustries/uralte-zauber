package org.fentanylsolutions.uraltezauber.common.magic;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

/** The spells cast from the caster's own reserve and shaped as they are cast. Every other spell uses wand mana. */
public final class ChanneledSpells {

    private static final Map<ResourceLocation, ChannelProfile> PROFILES = new HashMap<>();

    static {
        PROFILES.put(SpellIds.MAGIC_MISSILE, new MagicMissileChannel());
        PROFILES.put(SpellIds.THUNDERBOLT, new ThunderboltChannel());
        PROFILES.put(SpellIds.FREEZE, new FreezeChannel());
        PROFILES.put(SpellIds.DART, new DartChannel());
        PROFILES.put(SpellIds.TELEKINESIS, new TelekinesisChannel());
        NoviceChannels.register(PROFILES);
        PROFILES.put(SpellIds.FIREBALL, new FireballChannel());
        PROFILES.put(SpellIds.FORCEFIELD, new ForcefieldChannel());
    }

    /** The spell's channel profile, or {@code null} when it is cast from wand mana. */
    public static ChannelProfile get(ResourceLocation spellId) {
        return spellId == null ? null : PROFILES.get(spellId);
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
            || stats.canChannel(profile, profile.weakest(), definition.getElement());
    }

    private ChanneledSpells() {}
}
