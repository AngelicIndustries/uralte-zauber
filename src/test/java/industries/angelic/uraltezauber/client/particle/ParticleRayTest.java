package industries.angelic.uraltezauber.client.particle;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import net.minecraft.util.Vec3;

import org.junit.Test;

public class ParticleRayTest {

    @Test
    public void spreadStaysAcrossTheRayEvenWhenPointingStraightUpOrDown() {
        Vec3 start = Vec3.createVectorHelper(4, 27, -3);
        for (Vec3 aim : new Vec3[] { Vec3.createVectorHelper(0, 1, 0), Vec3.createVectorHelper(0, -1, 0),
            Vec3.createVectorHelper(3, 4, -5)
                .normalize() }) {
            ParticleRay ray = new ParticleRay(start, aim);
            Vec3 end = ray.point(10, 0, 0);
            assertEquals(10, start.distanceTo(end), 1e-6);
            Vec3 offset = end.subtract(ray.point(10, .3, .4));
            assertEquals(.5, offset.lengthVector(), 1e-6);
            assertEquals(0, offset.dotProduct(aim), 1e-6);
        }
    }

    @Test
    public void particlesOpenOutFromTheWand() {
        assertTrue(ParticleRay.taper(0) < ParticleRay.taper(1));
        assertTrue(ParticleRay.taper(1) < .5);
        assertEquals(1, ParticleRay.taper(4), 0);
        assertEquals(1, ParticleRay.taper(256), 0);
    }
}
