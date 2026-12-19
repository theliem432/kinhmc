package dev.kingbuilder.autobuild;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.*;

/** Bounded 3-D A*. It supports safe step-up/step-down movement and refuses void cells. */
public final class PathPlanner {
    public List<BlockPos> findPath(Level level, BlockPos start, BlockPos goal, int radius, int vertical) {
        BlockPos s = start.immutable();
        BlockPos g = goal.immutable();
        if (s.equals(g)) return List.of(s);

        PriorityQueue<Node> open = new PriorityQueue<>(Comparator.comparingDouble(Node::f));
        Map<BlockPos, Node> best = new HashMap<>();
        Node first = new Node(s, null, 0, heuristic(s, g));
        open.add(first);
        best.put(s, first);

        int minX = Math.min(s.getX(), g.getX()) - radius;
        int maxX = Math.max(s.getX(), g.getX()) + radius;
        int minZ = Math.min(s.getZ(), g.getZ()) - radius;
        int maxZ = Math.max(s.getZ(), g.getZ()) + radius;
        int minY = Math.max(level.dimensionType().minY(), Math.min(s.getY(), g.getY()) - vertical);
        int maxY = Math.min(level.dimensionType().minY() + level.dimensionType().height() - 1, Math.max(s.getY(), g.getY()) + vertical);

        while (!open.isEmpty()) {
            Node n = open.poll();
            Node current = best.get(n.pos);
            if (current != n) continue;
            if (n.pos.equals(g)) return reconstruct(n);

            for (int[] d : DIRS) {
                BlockPos p = n.pos.offset(d[0], d[1], d[2]);
                if (p.getX() < minX || p.getX() > maxX || p.getY() < minY || p.getY() > maxY || p.getZ() < minZ || p.getZ() > maxZ) continue;
                if (!walkable(level, n.pos, p)) continue;
                double ng = n.g + (d[1] == 0 ? 1.0 : 1.35);
                Node old = best.get(p);
                if (old == null || ng < old.g) {
                    Node nn = new Node(p, n, ng, ng + heuristic(p, g));
                    best.put(p, nn);
                    open.add(nn);
                }
            }
        }
        return List.of();
    }

    private boolean walkable(Level level, BlockPos from, BlockPos feet) {
        BlockState feetState = level.getBlockState(feet);
        BlockState headState = level.getBlockState(feet.above());
        if (!feetState.getCollisionShape(level, feet).isEmpty()) return false;
        if (!headState.getCollisionShape(level, feet.above()).isEmpty()) return false;

        BlockPos below = feet.below();
        if (!level.getBlockState(below).getCollisionShape(level, below).isEmpty()) return true;

        // Permit a one-block jump across a small gap only when the current position is supported.
        if (feet.getY() == from.getY() && !level.getBlockState(from.below()).getCollisionShape(level, from.below()).isEmpty()) {
            return Math.abs(feet.getX() - from.getX()) + Math.abs(feet.getZ() - from.getZ()) == 1;
        }
        return false;
    }

    private static double heuristic(BlockPos a, BlockPos b) {
        return Math.abs(a.getX()-b.getX()) + Math.abs(a.getY()-b.getY()) * 1.35 + Math.abs(a.getZ()-b.getZ());
    }

    private static List<BlockPos> reconstruct(Node n) {
        LinkedList<BlockPos> out = new LinkedList<>();
        while (n != null) { out.addFirst(n.pos); n = n.parent; }
        return out;
    }

    private record Node(BlockPos pos, Node parent, double g, double f) {}
    private static final int[][] DIRS = {
        {1,0,0},{-1,0,0},{0,0,1},{0,0,-1},
        {0,1,0},{0,-1,0}
    };
}
