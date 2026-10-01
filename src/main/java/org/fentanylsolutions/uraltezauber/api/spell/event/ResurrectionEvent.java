package org.fentanylsolutions.uraltezauber.api.spell.event;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.event.entity.player.PlayerEvent;

import cpw.mods.fml.common.eventhandler.Cancelable;

/** Cancellable server-side approval before the dead player's normal Forge respawn lifecycle begins. */
@Cancelable
public final class ResurrectionEvent extends PlayerEvent {

    private final EntityPlayerMP caster;

    public ResurrectionEvent(EntityPlayerMP deceased, EntityPlayerMP caster) {
        super(deceased);
        this.caster = caster;
    }

    public EntityPlayerMP getCaster() {
        return caster;
    }
}
