import java.util.HashSet;
import java.util.Set;


public class MinimalCoverTree<T> {
    private Metric<T> metric;
    private Node root;
    
    public MinimalCoverTree(Metric<T> metric) {
        this.metric = metric;
    }

    public void addPoint(T point) {
        if (root == null) {
            root = new Node(point);
            return;
        }

        // Compute cover sets
        CoverSet cover = new CoverSet(point, Set.of(root), Integer.MAX_VALUE, null);
        CoverSet next = cover.next();
        while (next.level > Integer.MIN_VALUE) {
            cover = next;
            next = cover.next();
        }

        // Compute parent
        Node parent = cover.getNearest();
        while (metric.distance(point, parent.point) >= Math.pow(2, cover.level)) {
            cover = cover.prev;
            parent = cover.getNearest();
        }

        parent.addChild(point);
    }

    class Node {
        T point;
        ChildrenSet children = new ChildrenSet(null, Integer.MIN_VALUE, null);

        Node(T point) {
            this.point = point;
        }

        void addChild(T child) {
            int level = (int) Math.floor(Math.log(metric.distance(child, point))/Math.log(2));

            ChildrenSet header = children;
            while (header.nextlevel > level) header = header.next;

            if (header.nextlevel == level) header.next.nodes.add(new Node(child));
            else {
                ChildrenSet set = new ChildrenSet(new Node(child), header.nextlevel, header.next);
                header.nextlevel = level;
                header.next = set;
            }
        }

        Node nextImplicit() {
            Node next = new Node(point);
            next.children = children.next;
            return next;
        }
    }

    class ChildrenSet {
        final Set<Node> nodes = new HashSet<>();
        int nextlevel;
        ChildrenSet next;

        ChildrenSet(Node node, int nextlevel, ChildrenSet next) {
            this.nodes.add(node); 
            this.nextlevel = nextlevel;
            this.next = next;
        }
    }

    class CoverSet {
        final T point;
        final Set<Node> nodes;
        int level;
        CoverSet prev;

        CoverSet(T point, Set<Node> nodes, int level, CoverSet prev) {
            this.point = point;
            this.nodes = nodes;
            this.level = level;
            this.prev = prev;
        }

        CoverSet next() {
            // Compute next level
            int nextLevel = Integer.MIN_VALUE;
            for (Node n: nodes) {
                nextLevel = Math.max(nextLevel, n.children.nextlevel);
            }
            
            // Compute next set of nodes, also shifting down the children head
            Set<Node> nextNodes = new HashSet<>();
            for (Node n: nodes) {
                if (n.children.nextlevel == nextLevel) {
                    nextNodes.add(n.nextImplicit());
                    nextNodes.addAll(n.children.next.nodes);
                } else nextNodes.add(n);
            }

            // Filter far point
            final int lvl = nextLevel; // required final variable for java lambda
            nextNodes.removeIf(n -> metric.distance(point, n.point) >= Math.pow(2, lvl+1));

            if (nextNodes.isEmpty()) nextLevel = Integer.MIN_VALUE;

            return new CoverSet(point, nextNodes, nextLevel, this);
        }

        Node getNearest() {
            double minSqDist = Double.POSITIVE_INFINITY;
            Node nearest = null;

            for (Node n: nodes) {
                double sqDist = metric.sqDistance(point, n.point);
                if (sqDist < minSqDist) {
                    minSqDist = sqDist;
                    nearest = n;
                }
            }

            return nearest;
        }
    }
}
