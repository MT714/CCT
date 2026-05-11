import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;

public class MyCompressedCoverTree<T> {
    private Metric<T> metric;
    private Node root;
    
    public MyCompressedCoverTree(Metric<T> metric) {
        this.metric = metric;
    }

    public Node addPoint(T p) {
        if (p == null) return null;

        if (root == null)
            return root = new Node(p, null);

        List<Set<Node>> Q = new ArrayList<>();
        List<Integer> i = new ArrayList<>();

        Set<Node> Qj = new HashSet<>();
        Qj.add(root);

        Q.add(Qj);
        i.add(Integer.MAX_VALUE);

        // Descent
        for (int ij = Next(Qj, Integer.MAX_VALUE); ij > Integer.MIN_VALUE; ij = Next(Qj, ij)) {
            final int iCurrent = ij;
            Qj = Children(Qj, ij);
            Qj.removeIf(q -> metric.distance(p, q.point) >= Math.pow(2, iCurrent + 1));
            
            Q.add(Qj);
            i.add(ij);
        }

        // Ascent
        Node parent = Qj.stream()
            .min(Comparator.comparingDouble(q -> metric.distance(p, q.point)))
            .orElseThrow();
        
        for (int j = Q.size()-1; metric.distance(p, parent.point) >= i.get(j); --j) {
            parent = Q.get(j-1).stream()
                .min(Comparator.comparingDouble(q -> metric.distance(p, q.point)))
                .orElseThrow();
        }

        // Assignment
        Node node = new Node(p, parent);
        parent.addChild(node);

        return node;
    }

    private int Next(Set<Node> Q, int i) {
        if (Q == null) throw new NullPointerException();
        if (i == Integer.MIN_VALUE) throw new IllegalArgumentException();

        int max = Integer.MIN_VALUE;

        for (Node q : Q)
            Integer.max(max, Next(q, i));

        return max;
    }

    private Set<Node> Children(Set<Node> Q, int i) {
        if (Q == null) throw new NullPointerException();
        if (i == Integer.MIN_VALUE) throw new IllegalArgumentException();

        Set<Node> children = new HashSet<>();
        for (Node q : Q)
            children.addAll(Children(q, i));

        return children;
    }

    private int Next(Node q, int i) {
        if (q == null) throw new NullPointerException();
        if (i == Integer.MIN_VALUE) throw new IllegalArgumentException();

        int current = q.maxChildrenLevel;

        while (current >= i)
            current = q.childrenSets.get(current).nextLevel;

        return current;
    }

    private Set<Node> Children(Node q, int i) {
        if (q == null) throw new NullPointerException();
        if (i == Integer.MIN_VALUE) throw new IllegalArgumentException();

        int lvl = q.maxChildrenLevel;
        ChildrenSet current = q.childrenSets.get(q.maxChildrenLevel);

        while (lvl > i)
            current = q.childrenSets.get(current.nextLevel);
    
        return lvl == i?
                current.set:
                new HashSet<>();
    }


    public class Node {
        final private T point;
        
        private int level;
        final List<ChildrenSet> childrenSets = new LinkedList<>();

        private int maxChildrenLevel = Integer.MIN_VALUE;
        //private int minChildrenLevel = Integer.MAX_VALUE;

        private Node(T point, Node parent) {
            if (point == null) throw new NullPointerException();

            this.point = point;
            this.level = parent == null?
                    Integer.MAX_VALUE:
                    (int) Math.floor(metric.distance(point, parent.point));
        }

        public T getPoint() { return point; }
        public int getLevel() { return level; }

        private void addChild(Node child) {
            if (child == null) throw new NullPointerException();
            if (child.level >= this.level) throw new IllegalArgumentException();

            if (child.level > maxChildrenLevel) {
                childrenSets.addFirst(new ChildrenSet(child, maxChildrenLevel));
                maxChildrenLevel = child.level;
                return;
            }

            var it = childrenSets.listIterator();
            while (it.hasNext()) {
                ChildrenSet curr = it.next();

                // Add to an existing set
                if (curr.level == child.level) {
                    curr.set.add(child);
                    return;
                }

                // Create a new set
                if (curr.nextLevel < child.level) {
                    it.add(new ChildrenSet(child, curr.nextLevel));
                    curr.nextLevel = child.level;
                    return;
                }
            }
        }

        public void removeChild(Node child) {
            if (child == null) throw new NullPointerException();

            var it = childrenSets.listIterator();
            while (it.hasNext()) {
                ChildrenSet curr = it.next();
                if (curr.level == child.level) {
                    if (curr.set.size() == 1) it.remove();
                    else curr.set.remove(child);

                    return;
                }
            }
        }
    }

    private class ChildrenSet {
        final Set<Node> set = new HashSet<>();
        final int level; // Not needed but makes the code cleaner
        int nextLevel;

        ChildrenSet(Node child, int next) {
            if (child == null) throw new NullPointerException();
            if (next == Integer.MAX_VALUE) throw new IllegalArgumentException();

            set.add(child);
            level = child.level;
            nextLevel = next;
        }
    }
}
