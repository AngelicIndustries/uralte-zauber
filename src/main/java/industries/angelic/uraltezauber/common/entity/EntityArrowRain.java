package industries.angelic.uraltezauber.common.entity;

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
        int count = StormVolley.count(radius, ticksExisted);
        var owner = getOwnerIdentity();
        double angle = Math.toRadians(rotationYaw + 90);
        double vx = Math.cos(angle), vz = Math.sin(angle);
        for (int i = 0; i < count; i++) {
            EntityRainArrow arrow = new EntityRainArrow(worldObj, owner, power, i > 0);
            arrow.setPosition(
                posX + (rand.nextDouble() - 0.5) * width,
                posY + rand.nextDouble() * height,
                posZ + (rand.nextDouble() - 0.5) * width);
            arrow.setThrowableHeading(vx, -0.6, vz, (float) Math.sqrt(1.36), 0);
            worldObj.spawnEntityInWorld(arrow);
        }
    }
}
