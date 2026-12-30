package industries.angelic.uraltezauber.client.particle;

import net.minecraft.util.Vec3;

/** Offsets across a ray, including when the wand points straight up or down. */
final class ParticleRay {

    private final Vec3 start, direction, across, up;

    ParticleRay(Vec3 start, Vec3 direction) {
        this.start = start;
        this.direction = direction;
        Vec3 axis = Math.abs(direction.yCoord) > .99 ? Vec3.createVectorHelper(1, 0, 0)
            : Vec3.createVectorHelper(0, 1, 0);
        across = direction.crossProduct(axis)
            .normalize();
        up = across.crossProduct(direction);
    }

    /** Keep the first few particles small enough to see past the tip in first person. */
    static float taper(double along) {
        return (float) Math.min(1, .14 + along * .28);
    }

    Vec3 point(double along, double x, double y) {
        return start.addVector(
            direction.xCoord * along + across.xCoord * x + up.xCoord * y,
            direction.yCoord * along + across.yCoord * x + up.yCoord * y,
            direction.zCoord * along + across.zCoord * x + up.zCoord * y);
    }
}
