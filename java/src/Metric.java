@FunctionalInterface
public interface Metric<T> {

    /**
     * Compute the distance between two points a and b.
     * 
     * @param a the first point
     * @param b the second point
     * 
     * @return the distance between a and b
     */
    double distance(T a, T b);

    /**
     * Compute the square of the distance between two points a and b.
     * 
     * @param a the first point
     * @param b the second point
     * 
     * @return the square of the distance between a and b
     */
    default double sqDistance(T a, T b) {
        double d = distance(a, b);
        return d * d;
    }
}
