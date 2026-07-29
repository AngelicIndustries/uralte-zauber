package org.fentanylsolutions.uraltezauber.api.spell.event;

import java.util.Objects;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.entity.player.PlayerEvent;

import cpw.mods.fml.common.eventhandler.Cancelable;

/**
 * Fired immediately before a spell is added to a player's discovered-spell
 * set. Cancelling this event prevents the discovery without undoing the action
 * which would otherwise have revealed it.
 */
@Cancelable
public final class SpellDiscoverEvent extends PlayerEvent {

    private final ResourceLocation spellId;
    private final Source source;

    public SpellDiscoverEvent(EntityPlayer player, ResourceLocation spellId, Source source) {
        super(Objects.requireNonNull(player, "player"));
        this.spellId = Objects.requireNonNull(spellId, "spellId");
        this.source = Objects.requireNonNull(source, "source");
    }

    public ResourceLocation getSpellId() {
        return spellId;
    }

    public Source getSource() {
        return source;
    }

    public enum Source {
        CASTING,
        IDENTIFICATION_SCROLL,
        COMMAND,
        PURCHASE,
        OTHER
    }
}
