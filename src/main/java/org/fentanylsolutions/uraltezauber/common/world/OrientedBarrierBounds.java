package org.fentanylsolutions.uraltezauber.common.world;

import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

/**
 * A thin upright oriented box with an AABB broad phase. Vanilla calls virtual
 * intercept/offset methods, so arrows and movement get the same narrow phase
 * without replacing the world's collision pipeline.
 */
public final class OrientedBarrierBounds extends AxisAlignedBB {

    private double centerX, centerZ;
    private final double halfWidth, halfDepth, cos, sin;

    public OrientedBarrierBounds(double x, double y, double z, double width, double height, double depth, double yaw) {
        this(x, y, z, width / 2, height, depth / 2, Math.cos(Math.toRadians(yaw)), Math.sin(Math.toRadians(yaw)));
    }

    private OrientedBarrierBounds(double x, double y, double z, double hw, double height, double hd, double cos,
        double sin) {
        super(
            x - Math.abs(cos) * hw - Math.abs(sin) * hd,
            y,
            z - Math.abs(sin) * hw - Math.abs(cos) * hd,
            x + Math.abs(cos) * hw + Math.abs(sin) * hd,
            y + height,
            z + Math.abs(sin) * hw + Math.abs(cos) * hd);
        centerX = x;
        centerZ = z;
        halfWidth = hw;
        halfDepth = hd;
        this.cos = cos;
        this.sin = sin;
    }

    @Override
    public AxisAlignedBB copy() {
        return new OrientedBarrierBounds(centerX, minY, centerZ, halfWidth, maxY - minY, halfDepth, cos, sin);
    }

    @Override
    public AxisAlignedBB expand(double x, double y, double z) {
        return new OrientedBarrierBounds(
            centerX,
            minY - y,
            centerZ,
            Math.max(0, halfWidth + Math.abs(cos) * x + Math.abs(sin) * z),
            Math.max(0, maxY - minY + 2 * y),
            Math.max(0, halfDepth + Math.abs(sin) * x + Math.abs(cos) * z),
            cos,
            sin);
    }

    @Override
    public AxisAlignedBB offset(double x, double y, double z) {
        centerX += x;
        centerZ += z;
        return super.offset(x, y, z);
    }

    @Override
    public AxisAlignedBB getOffsetBoundingBox(double x, double y, double z) {
        return copy().offset(x, y, z);
    }

    @Override
    public boolean isVecInside(Vec3 point) {
        double dx = point.xCoord - centerX, dz = point.zCoord - centerZ;
        return point.yCoord > minY && point.yCoord < maxY
            && Math.abs(dx * cos + dz * sin) < halfWidth
            && Math.abs(-dx * sin + dz * cos) < halfDepth;
    }

    @Override
    public MovingObjectPosition calculateIntercept(Vec3 start, Vec3 end) {
        var local = AxisAlignedBB.getBoundingBox(-halfWidth, minY, -halfDepth, halfWidth, maxY, halfDepth);
        var hit = local.calculateIntercept(local(start), local(end));
        if (hit == null) return null;
        double x = hit.hitVec.xCoord, z = hit.hitVec.zCoord;
        hit.hitVec = Vec3
            .createVectorHelper(centerX + x * cos - z * sin, hit.hitVec.yCoord, centerZ + x * sin + z * cos);
        return hit;
    }

    private Vec3 local(Vec3 v) {
        double dx = v.xCoord - centerX, dz = v.zCoord - centerZ;
        return Vec3.createVectorHelper(dx * cos + dz * sin, v.yCoord, -dx * sin + dz * cos);
    }

    @Override
    public boolean intersectsWith(AxisAlignedBB other) {
        return other.maxY > minY && other.minY < maxY && overlapsHorizontal(other);
    }

    private boolean overlapsHorizontal(AxisAlignedBB other) {
        if (other.maxX <= minX || other.minX >= maxX || other.maxZ <= minZ || other.minZ >= maxZ) return false;
        double dx = (other.minX + other.maxX) / 2 - centerX, dz = (other.minZ + other.maxZ) / 2 - centerZ,
            hx = (other.maxX - other.minX) / 2, hz = (other.maxZ - other.minZ) / 2;
        return Math.abs(dx * cos + dz * sin) < halfWidth + hx * Math.abs(cos) + hz * Math.abs(sin)
            && Math.abs(-dx * sin + dz * cos) < halfDepth + hx * Math.abs(sin) + hz * Math.abs(cos);
    }

    @Override
    public double calculateXOffset(AxisAlignedBB other, double amount) {
        return horizontalOffset(other, amount, true);
    }

    @Override
    public double calculateZOffset(AxisAlignedBB other, double amount) {
        return horizontalOffset(other, amount, false);
    }

    @Override
    public double calculateYOffset(AxisAlignedBB other, double amount) {
        if (!overlapsHorizontal(other)) return amount;
        if (amount > 0 && other.maxY <= minY) return Math.min(amount, minY - other.maxY);
        if (amount < 0 && other.minY >= maxY) return Math.max(amount, maxY - other.minY);
        return amount;
    }

    private double horizontalOffset(AxisAlignedBB other, double amount, boolean xAxis) {
        if (amount == 0 || other.maxY <= minY || other.minY >= maxY || overlapsHorizontal(other)) return amount;
        double dx = (other.minX + other.maxX) / 2 - centerX, dz = (other.minZ + other.maxZ) / 2 - centerZ,
            hx = (other.maxX - other.minX) / 2, hz = (other.maxZ - other.minZ) / 2, enter = 0, leave = 1;
        for (int axis = 0; axis < 4; axis++) {
            double nx = axis == 0 ? 1 : axis == 1 ? 0 : axis == 2 ? cos : -sin,
                nz = axis == 0 ? 0 : axis == 1 ? 1 : axis == 2 ? sin : cos;
            double distance = dx * nx + dz * nz, velocity = amount * (xAxis ? nx : nz);
            double radius = halfWidth * Math.abs(cos * nx + sin * nz) + halfDepth * Math.abs(-sin * nx + cos * nz)
                + hx * Math.abs(nx)
                + hz * Math.abs(nz);
            if (Math.abs(velocity) < 1e-12) {
                if (Math.abs(distance) >= radius) return amount;
                continue;
            }
            double a = (-radius - distance) / velocity, b = (radius - distance) / velocity;
            enter = Math.max(enter, Math.min(a, b));
            leave = Math.min(leave, Math.max(a, b));
            if (enter > leave) return amount;
        }
        return leave > 0 && enter >= 0 && enter <= 1 ? amount * Math.max(0, enter - 1e-8) : amount;
    }
}
