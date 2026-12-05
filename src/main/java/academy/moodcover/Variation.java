package academy.moodcover;

public enum Variation {
    LINEAR {
        @Override
        public Point apply(Point point) {
            return point;
        }
    },

    SINUSOIDAL {
        @Override
        public Point apply(Point point) {
            return new Point(Math.sin(point.x()), Math.sin(point.y()));
        }
    },

    SPHERICAL {
        @Override
        public Point apply(Point point) {
            double radiusSquared = point.x() * point.x() + point.y() * point.y();

            if (radiusSquared < MIN_RADIUS_SQUARED) {
                return new Point(0, 0);
            }

            return new Point(point.x() / radiusSquared, point.y() / radiusSquared);
        }
    },

    SWIRL {
        @Override
        public Point apply(Point point) {
            double radiusSquared = point.x() * point.x() + point.y() * point.y();

            double sin = Math.sin(radiusSquared);
            double cos = Math.cos(radiusSquared);

            return new Point(point.x() * sin - point.y() * cos, point.x() * cos + point.y() * sin);
        }
    };

    private static final double MIN_RADIUS_SQUARED = 1.0e-12;

    public abstract Point apply(Point point);
}
