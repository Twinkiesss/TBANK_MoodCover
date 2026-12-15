package academy.moodcover;

import java.util.Locale;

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
            double radius = point.x() * point.x() + point.y() * point.y();
            if (radius < ZERO_RADIUS_THRESHOLD) {
                return new Point(0.0, 0.0);
            }
            return new Point(point.x() / radius, point.y() / radius);
        }
    },
    SWIRL {
        @Override
        public Point apply(Point point) {
            double radius = point.x() * point.x() + point.y() * point.y();
            double sin = Math.sin(radius);
            double cos = Math.cos(radius);

            return new Point(point.x() * sin - point.y() * cos, point.x() * cos + point.y() * sin);
        }
    },
    POLAR {
        @Override
        public Point apply(Point point) {
            double radius = Math.hypot(point.x(), point.y());
            double angle = Math.atan2(point.y(), point.x());

            return new Point(angle / Math.PI, radius - 1.0);
        }
    },
    HORSESHOE {
        @Override
        public Point apply(Point point) {
            double radius = Math.hypot(point.x(), point.y());
            if (radius < ZERO_RADIUS_THRESHOLD) {
                return new Point(0.0, 0.0);
            }

            double x = (point.x() - point.y()) * (point.x() + point.y()) / radius;
            double y = 2.0 * point.x() * point.y() / radius;

            return new Point(x, y);
        }
    };

    private static final double ZERO_RADIUS_THRESHOLD = 1.0e-12;

    public abstract Point apply(Point point);

    public static Variation fromName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Transformation name must not be empty");
        }

        try {
            return Variation.valueOf(name.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Unknown transformation: " + name);
        }
    }
}
