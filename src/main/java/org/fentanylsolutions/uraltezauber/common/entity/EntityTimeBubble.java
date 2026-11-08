package org.fentanylsolutions.uraltezauber.common.entity;

import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.common.spell.TimeDilation;

/** Stationary, saved time field. Inherited power is its tick rate (1/6 slow, 2 fast by default). */
public final class EntityTimeBubble extends EntityTimedArea {

    public EntityTimeBubble(World world) {
        super(world);
        resize();
    }

    @Override
    protected void resize() {
        setSize((float) (radius * 2), (float) (radius * 2));
        yOffset = (float) radius;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (worldObj.isRemote && ticksExisted == 1 && !isDead && remaining(0) > 0)
            org.fentanylsolutions.uraltezauber.UralteZauber.proxy.playTimeBubbleAmbient(this);
    }

    public boolean accelerated() {
        return power > 1;
    }

    /** How many ticks pass outside for each one inside; a bubble of no power (a Peculiar Pocketwatch's) stops time. */
    public int interval() {
        if (power <= 0) return TimeDilation.FROZEN;
        return Math.max(2, Math.min(254, Math.round(1 / Math.max(1F / 254, power))));
    }

    public int extraTicks() {
        return Math.max(0, Math.min(8, Math.round(power) - 1));
    }
}
