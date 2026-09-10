@FunctionalInterface
public interface Metric<T> {

    double distance(T x, T y);
}
