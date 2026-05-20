@FunctionalInterface
public interface Metric<T> {

    /**
     * Calculate the distance between two points a and b.
     * @param a the first point
     * @param b the second point
     * @return the distance between a and b
     */
    double distance(T a, T b);

    default double sqDistance(T a, T b) {
        double d = distance(a, b);
        return d * d;
    }
}
