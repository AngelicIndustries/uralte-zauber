package org.fentanylsolutions.uraltezauber.common.entity;

import net.minecraft.world.World;

public final class EntityArrowRain extends EntityTimedArea {

    public EntityArrowRain(World world) {
        super(world);
        resize();
    }

    @Override
    protected void resize() {
        setSize((float) (radius * 2), 5);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (isDead || worldObj.isRemote) return;
        EntityRainArrow arrow = new EntityRainArrow(worldObj, getOwnerIdentity(), power);
        arrow.setPosition(
            posX + (rand.nextDouble() - 0.5) * width,
            posY + rand.nextDouble() * height,
            posZ + (rand.nextDouble() - 0.5) * width);
        double angle = Math.toRadians(rotationYaw + 90);
        arrow.setThrowableHeading(Math.cos(angle), -0.6, Math.sin(angle), (float) Math.sqrt(1.36), 0);
        worldObj.spawnEntityInWorld(arrow);
    }
}
