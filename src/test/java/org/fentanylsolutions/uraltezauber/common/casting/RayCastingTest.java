package org.fentanylsolutions.uraltezauber.common.casting;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import java.util.Arrays;
import java.util.Collections;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.junit.Test;

public class RayCastingTest {

    @Test
    public void selectsNearestEntityAlongRay() {
        EntityZombie near = zombieAt(2, 0, 0);
        EntityZombie far = zombieAt(5, 0, 0);

        MovingObjectPosition hit = RayCasting.nearestEntityHit(
            Vec3.createVectorHelper(0, 1, 0),
            Vec3.createVectorHelper(10, 1, 0),
            Arrays.asList(far, near));

        assertSame(near, hit.entityHit);
    }

    @Test
    public void includesNonCollidableItemEntitiesLikeOfficialRayTracer() {
        EntityItem item = new EntityItem((World) null);
        item.setPosition(4, 1, 0);

        MovingObjectPosition hit = RayCasting.nearestEntityHit(
            Vec3.createVectorHelper(0, 1, 0),
            Vec3.createVectorHelper(10, 1, 0),
            Collections.singletonList(item));

        assertSame(item, hit.entityHit);
    }

    @Test
    public void doesNotSelectEntitiesPastClippedBlockEndpoint() {
        EntityZombie behindBlock = zombieAt(5, 0, 0);

        MovingObjectPosition hit = RayCasting.nearestEntityHit(
            Vec3.createVectorHelper(0, 1, 0),
            Vec3.createVectorHelper(4, 1, 0),
            Collections.singletonList(behindBlock));

        assertNull(hit);
    }

    @Test
    public void aimAssistExpandsLivingTargetsOnlyWhenRequested() {
        EntityZombie target = zombieAt(4, 0, 0.9);
        Vec3 origin = Vec3.createVectorHelper(0, 1, 0);
        Vec3 end = Vec3.createVectorHelper(10, 1, 0);

        assertNull(RayCasting.nearestEntityHit(origin, end, Collections.singletonList(target)));
        assertSame(target, RayCasting.nearestEntityHit(origin, end, Collections.singletonList(target), 0.6F).entityHit);
    }

    @Test
    public void canIgnoreLivingTargetsWithoutIgnoringItems() {
        EntityZombie living = zombieAt(2, 0, 0);
        EntityItem item = new EntityItem((World) null);
        item.setPosition(4, 1, 0);

        MovingObjectPosition hit = RayCasting.nearestEntityHit(
            Vec3.createVectorHelper(0, 1, 0),
            Vec3.createVectorHelper(10, 1, 0),
            Arrays.asList(living, item),
            0,
            true);

        assertSame(item, hit.entityHit);
    }

    @Test
    public void visualOffsetStillTerminatesAtAuthoritativeHitPoint() {
        EntityZombie caster = zombieAt(0, 0, 0);
        Vec3 targetOrigin = Vec3.createVectorHelper(0, caster.getEyeHeight(), 0);
        SpellRayTrace targeting = new SpellRayTrace(targetOrigin, Vec3.createVectorHelper(0, 0, 1), null, 10);

        SpellRayTrace visual = RayCasting.visualTrace(caster, targeting);

        assertEquals(targeting.getEnd().xCoord, visual.getEnd().xCoord, 0.000001);
        assertEquals(targeting.getEnd().yCoord, visual.getEnd().yCoord, 0.000001);
        assertEquals(targeting.getEnd().zCoord, visual.getEnd().zCoord, 0.000001);
        assertEquals(targetOrigin.yCoord - RayCasting.VISUAL_Y_OFFSET, visual.getOrigin().yCoord, 0.000001);
    }

    private static EntityZombie zombieAt(double x, double y, double z) {
        EntityZombie zombie = new EntityZombie((World) null);
        zombie.setPosition(x, y, z);
        return zombie;
    }
}
