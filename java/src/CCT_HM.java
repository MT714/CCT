import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.Set;

public class CCT_HM<T> implements Serializable {
    private static final long serialVersionUID = 1L;
    private Node root;
    private transient Metric<T> metric;

    private static final int TOP_LEVEL = Integer.MAX_VALUE;
    private static final int BOTTOM_LEVEL = Integer.MIN_VALUE;

    public CCT_HM(T root, Metric<T> metric) {
        this.root = new Node(Objects.requireNonNull(root));
        this.metric = Objects.requireNonNull(metric);
    }

    public void insert(T p) {
        Objects.requireNonNull(p);

        NodeTracker parent = new NodeTracker();
        Set<NodeTracker> Q = new HashSet<>();
        Q.add(parent);
        int l = nextLevel(Q, TOP_LEVEL);

        while (l > BOTTOM_LEVEL) {
            Q = nextCandidates(Q, l);

            double minDist = Double.POSITIVE_INFINITY;

            double radius = Math.scalb(1.0, l);
            for (var it = Q.iterator(); it.hasNext();) {
                NodeTracker node = it.next();

                double dist = metric.distance(p, node.point());

                if (dist >= 2 * radius) it.remove();
                else if (dist < radius && dist < minDist) {
                    minDist = dist;
                    parent = node;
                }
            }

            l = nextLevel(Q, l);
        }

        // assign parent
        int level = Math.getExponent(metric.distance(p, parent.point()));
        while (level < parent.info.nextLevel)
            parent = parent.selfChild();

        if (level > parent.info.nextLevel) {
            // need to create new level
            NodeInfo newLevel = new NodeInfo(parent.nextLevel(), parent.info.selfChild);
            parent.info.nextLevel = level;
            parent.info.selfChild = newLevel;
        }

        // Here level == parent.info.nextlevel
        parent.info.selfChild.siblings.add(new Node(p));
        parent.info.size++;
        while (parent.parent != null) {
            parent = parent.parent;
            parent.info.size++;
        }
    }

    public T searchNearest(T q) {
        Objects.requireNonNull(q);

        Set<ExplicitNode> Q = new HashSet<>();
        Q.add(new ExplicitNode(root, null));
        int l = TOP_LEVEL;
        
        double minDist = metric.distance(q, root.point);
        double radius = Double.POSITIVE_INFINITY;
        do {
            l = nextLevel(Q, l);
            var cand = l == BOTTOM_LEVEL? new HashSet<>(Q): nextCandidates(Q, l);
            Q.clear();

            for (var c: cand) {
                double dist = metric.distance(q, c.point);
                if (dist < minDist) minDist = dist;
            }

            radius = Math.scalb(1.0, l+1);

            for (var c: cand)
                if (metric.distance(q, c.point) <= minDist + radius) Q.add(c);


        } while (minDist < 3 * radius);

        var T = collectNodes(Q);
        T nn = null;
        minDist = Double.POSITIVE_INFINITY;
        for (var node: T) {
            double dist = metric.distance(q, node.point);
            if (dist < minDist) {
                minDist = dist;
                nn = node.point;
            }
        }

        return nn;
    }

    public List<T> searchKNearest(T q, int k) {
        Objects.requireNonNull(q);
        if (k < 1) throw new IllegalArgumentException();

        Set<ExplicitNode> Q = new HashSet<>();
        Q.add(new ExplicitNode(root, null));
        int l = TOP_LEVEL;
        
        double minDist = metric.distance(q, root.point);
        double radius = Double.POSITIVE_INFINITY;
        do {
            l = nextLevel(Q, l);
            var cand = l == BOTTOM_LEVEL? new HashSet<>(Q): nextCandidates(Q, l);
            Q.clear();

            minDist = lambdaPointDist(q, cand, k);

            radius = Math.scalb(1.0, l+1);

            for (var c: cand)
                if (metric.distance(q, c.point) <= minDist + 2 * radius) Q.add(c);


        } while (minDist < 2 * radius);

        var T = collectNodes(Q);
        var knn = bruteForce(q, T, k);

        List<T> list = new ArrayList<>(k);
        for (var nn: knn) list.add(nn.point);
        return list;
    }

    private int nextLevel(Set<ExplicitNode> Q, int l) {
        int next = BOTTOM_LEVEL;
        for (ExplicitNode node: Q)
            next = Math.max(next, node.nextLevel());
        return next;
    }

    private Set<ExplicitNode> nextCandidates(Set<ExplicitNode> Q, int l) {
        Set<ExplicitNode> result = new HashSet<>();

        for (ExplicitNode node: Q) {
            if (node.nextLevel() == l) {
                result.add(node.selfChild());
                for (Node child: node.nextChildren())
                    result.add(new ExplicitNode(child, node));
            } else result.add(node);
        }

        return result;
    }

    private double lambdaPointDist(T q, Set<ExplicitNode> cand, int k) {
        var list = bruteForce(q, cand, k);
        int size = 0;
        for (int i = 0; i < list.size(); i++) {
            size += list.get(i).info.size;
            if (size >= k) return metric.distance(q, list.get(i).point);
        }

        return metric.distance(q, list.get(list.size() - 1).point);
    }

    private Set<ExplicitNode> collectNodes(Set<ExplicitNode> Q) {
        Set<ExplicitNode> result = new HashSet<>();

        for (var node: Q) {
            result.add(node);
            while (node.nextLevel() > BOTTOM_LEVEL) {
                for (var child: node.nextChildren())
                    result.add(new ExplicitNode(child, node));
                node = node.selfChild();
            } 
        }

        return result;
    }

    private List<ExplicitNode> bruteForce(T q, Set<ExplicitNode> S, int k) {
        Comparator<ExplicitNode> worstFirst = (a, b) -> Double.compare(metric.distance(q, b.point), metric.distance(q, a.point));
        PriorityQueue<ExplicitNode> heap = new PriorityQueue<>(k+1, worstFirst);
        for (ExplicitNode node: S) {
            heap.offer(node);
            if (heap.size() > k) heap.poll();
        }

        List<ExplicitNode> result = new ArrayList<>(heap.size());
        while (!heap.isEmpty()) result.add(heap.poll());
        Collections.reverse(result);
        return result;
    }

    private class Node implements Serializable {
        public final T point;
        public final ChildrenMap children = new ChildrenMap();
        public int topLevel = BOTTOM_LEVEL;

        public Node(T point) {
            this.point = point;
        }

        @Override
        public boolean equals(Object obj) {
            return obj instanceof CCT_HM.Node n && point == n.point;
        }

        @Override
        public int hashCode() {
            return point.hashCode();
        }
    }

    private class ChildrenMap implements Serializable {
        private final Map<Integer, MapValue> map = new HashMap<>();

        private class MapValue {
            public final Set<Node> nodes = new HashSet<>();
            public int nextLevel;

            public int size = 1;
        }
    }

    private class NodeTracker {
        public final Node node;
        public int level;

        public T point() {
            return node.point;
        }

        @Override
        public boolean equals(Object obj) {
            // for the hash set we don't need to include the level in the equality
            return obj instanceof CCT_HM.NodeTracker nt && node == nt.node;
        }

        @Override
        public int hashCode() {
            return node.hashCode();
        }
    }
}
