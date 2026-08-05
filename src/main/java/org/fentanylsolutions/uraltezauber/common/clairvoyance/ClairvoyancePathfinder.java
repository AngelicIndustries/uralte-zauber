package org.fentanylsolutions.uraltezauber.common.clairvoyance;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

import net.minecraft.entity.EntityLiving;
import net.minecraft.pathfinding.PathFinder;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import com.github.bsideup.jabel.Desugar;

/**
 * The 1.12 Clairvoyance A* search adapted to 1.7's path collision rules.
 * Unlike vanilla 1.7 pathfinding, the number of expanded nodes is explicitly
 * bounded and unloaded chunks are treated as impassable instead of being
 * synchronously loaded by the spell.
 */
public final class ClairvoyancePathfinder {

    private static final int MAX_OPTIONS = 4;

    private final Map<Coordinate, Node> nodes = new HashMap<>();
    private final PriorityQueue<QueueEntry> open = new PriorityQueue<>(
        Comparator.comparingDouble(QueueEntry::score)
            .thenComparingLong(QueueEntry::sequence));
    private final Node[] options = new Node[MAX_OPTIONS];

    private World world;
    private EntityLiving entity;
    private PathPoint entitySize;
    private long sequence;

    public ClairvoyancePath findPath(World world, EntityLiving entity, ClairvoyanceTarget target, float range,
        int nodeBudget) {
        if (world == null || entity == null
            || target == null
            || range <= 0
            || !Float.isFinite(range)
            || nodeBudget <= 0) {
            return null;
        }
        this.world = world;
        this.entity = entity;
        entitySize = new PathPoint(
            MathHelper.floor_float(entity.width + 1),
            MathHelper.floor_float(entity.height + 1),
            MathHelper.floor_float(entity.width + 1));
        nodes.clear();
        open.clear();
        sequence = 0;

        int startY = MathHelper.floor_double(entity.boundingBox.minY + 0.5);
        Node start = node(
            MathHelper.floor_double(entity.boundingBox.minX),
            startY,
            MathHelper.floor_double(entity.boundingBox.minZ));
        Node end = node(target.x(), target.y(), target.z());
        start.distanceFromOrigin = 0;
        start.totalCost = 0;
        enqueue(start, manhattan(start, end));

        Node closest = start;
        int expanded = 0;
        while (!open.isEmpty() && expanded < nodeBudget) {
            QueueEntry entry = open.poll();
            Node current = entry.node();
            if (current.closed || entry.revision() != current.queueRevision) {
                continue;
            }
            expanded++;
            if (current == end) {
                closest = end;
                break;
            }
            if (manhattan(current, end) < manhattan(closest, end)) {
                closest = current;
            }
            current.closed = true;

            int optionCount = findOptions(current);
            for (int index = 0; index < optionCount; index++) {
                Node candidate = options[index];
                if (candidate.closed) {
                    continue;
                }
                float step = manhattan(current, candidate);
                float distanceFromOrigin = current.distanceFromOrigin + step;
                float totalCost = current.totalCost + step;
                if (distanceFromOrigin >= range || totalCost >= candidate.totalCost) {
                    continue;
                }
                candidate.previous = current;
                candidate.distanceFromOrigin = distanceFromOrigin;
                candidate.totalCost = totalCost;
                enqueue(candidate, totalCost + manhattan(candidate, end));
            }
        }

        if (closest == start) {
            return null;
        }
        List<ClairvoyancePath.Point> points = buildPath(closest);
        return points.size() > ClairvoyancePath.MAX_PACKET_POINTS ? null : new ClairvoyancePath(points);
    }

    private int findOptions(Node current) {
        int count = 0;
        int stepUp = verticalOffset(current.x, current.y + 1, current.z) == 1 ? 1 : 0;
        Node south = safePoint(current.x, current.y, current.z + 1, stepUp);
        Node west = safePoint(current.x - 1, current.y, current.z, stepUp);
        Node east = safePoint(current.x + 1, current.y, current.z, stepUp);
        Node north = safePoint(current.x, current.y, current.z - 1, stepUp);
        if (south != null) {
            options[count++] = south;
        }
        if (west != null) {
            options[count++] = west;
        }
        if (east != null) {
            options[count++] = east;
        }
        if (north != null) {
            options[count++] = north;
        }
        return count;
    }

    private Node safePoint(int x, int y, int z, int stepUp) {
        Node result = null;
        int offset = verticalOffset(x, y, z);
        if (offset == 2) {
            return node(x, y, z);
        }
        if (offset == 1) {
            result = node(x, y, z);
        }
        if (result == null && stepUp > 0 && offset != -3 && offset != -4 && verticalOffset(x, y + stepUp, z) == 1) {
            y += stepUp;
            result = node(x, y, z);
        }
        if (result == null) {
            return null;
        }

        int fallDistance = 0;
        int below = 0;
        while (y > ClairvoyanceTarget.MIN_Y) {
            below = verticalOffset(x, y - 1, z);
            if (below != 1) {
                break;
            }
            if (fallDistance++ >= entity.getMaxSafePointTries()) {
                return null;
            }
            y--;
            if (y > ClairvoyanceTarget.MIN_Y) {
                result = node(x, y, z);
            }
        }
        return below == -2 ? null : result;
    }

    private int verticalOffset(int x, int y, int z) {
        int maxX = x + entitySize.xCoord - 1;
        int maxY = y + entitySize.yCoord - 1;
        int maxZ = z + entitySize.zCoord - 1;
        if (!world.checkChunksExist(x, y, z, maxX, maxY, maxZ)) {
            return 0;
        }
        return PathFinder.func_82565_a(entity, x, y, z, entitySize, false, false, true);
    }

    private Node node(int x, int y, int z) {
        return nodes.computeIfAbsent(new Coordinate(x, y, z), ignored -> new Node(x, y, z));
    }

    private void enqueue(Node node, float score) {
        node.queueRevision++;
        open.add(new QueueEntry(node, score, sequence++, node.queueRevision));
    }

    private static float manhattan(Node first, Node second) {
        return Math.abs(first.x - second.x) + Math.abs(first.y - second.y) + Math.abs(first.z - second.z);
    }

    private static List<ClairvoyancePath.Point> buildPath(Node end) {
        List<ClairvoyancePath.Point> reversed = new ArrayList<>();
        for (Node point = end; point != null; point = point.previous) {
            reversed.add(new ClairvoyancePath.Point(point.x, point.y, point.z));
        }
        List<ClairvoyancePath.Point> result = new ArrayList<>(reversed.size());
        for (int index = reversed.size() - 1; index >= 0; index--) {
            result.add(reversed.get(index));
        }
        return result;
    }

    @Desugar
    private record Coordinate(int x, int y, int z) {}

    @Desugar
    private record QueueEntry(Node node, float score, long sequence, int revision) {}

    private static final class Node {

        private final int x;
        private final int y;
        private final int z;
        private float distanceFromOrigin = Float.POSITIVE_INFINITY;
        private float totalCost = Float.POSITIVE_INFINITY;
        private Node previous;
        private boolean closed;
        private int queueRevision;

        private Node(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }
}
