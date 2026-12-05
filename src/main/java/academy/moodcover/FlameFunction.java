package academy.moodcover;

import java.util.Objects;

public record FlameFunction(AffineTransform affine, Variation variation, double weight, int color) {

    private static final int MAX_RGB_COLOR = 0xFFFFFF;

    public FlameFunction {
        Objects.requireNonNull(affine, "affine must not be null");
        Objects.requireNonNull(variation, "variation must not be null");

        if (!Double.isFinite(weight) || weight <= 0) {
            throw new IllegalArgumentException("Function weight must be positive and finite");
        }

        if (color < 0 || color > MAX_RGB_COLOR) {
            throw new IllegalArgumentException("Color must be a valid RGB value");
        }
    }

    public Point apply(Point point) {
        return variation.apply(affine.apply(point));
    }
}
