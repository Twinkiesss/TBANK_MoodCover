package academy.moodcover;

public record AffineTransform(double a, double b, double c, double d, double e, double f) {

    public Point apply(Point point) {
        double x = a * point.x() + b * point.y() + c;
        double y = d * point.x() + e * point.y() + f;
        return new Point(x, y);
    }

    public static AffineTransform identity() {
        return new AffineTransform(1, 0, 0, 0, 1, 0);
    }
}
