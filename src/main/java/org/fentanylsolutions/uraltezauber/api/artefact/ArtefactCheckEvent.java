package org.fentanylsolutions.uraltezauber.api.artefact;

import java.util.Objects;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraftforge.event.entity.player.PlayerEvent;

import cpw.mods.fml.common.eventhandler.Cancelable;
import cpw.mods.fml.common.eventhandler.Event;

/**
 * Fired on both logical sides whenever an artefact's active state is queried.
 * Cancelling or returning {@link Result#DENY} disables it; returning
 * {@link Result#ALLOW} activates it without an equipped stack.
 */
@Cancelable
@Event.HasResult
public final class ArtefactCheckEvent extends PlayerEvent {

    private final Item artefact;

    public ArtefactCheckEvent(EntityPlayer player, Item artefact) {
        super(Objects.requireNonNull(player, "player"));
        this.artefact = Objects.requireNonNull(artefact, "artefact");
    }

    public Item getArtefact() {
        return artefact;
    }
}
