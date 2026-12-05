package academy.moodcover;

import java.util.List;

public record RenderConfig(
        int width, int height, int iterationCount, long seed, String output, List<FlameFunction> functions) {
    private static final int DEFAULT_WIDTH = 1920;
    private static final int DEFAULT_HEIGHT = 1080;
    private static final int DEFAULT_ITERATIONS = 250_000;
    private static final long DEFAULT_SEED = 42L;

    private static final double LINEAR_A = 0.75;
    private static final double LINEAR_B = 0.0;
    private static final double LINEAR_C = -0.15;
    private static final double LINEAR_D = 0.75;
    private static final double LINEAR_E = 0.0;
    private static final double LINEAR_F = 0.0;

    private static final double SINUSOIDAL_A = 0.65;
    private static final double SINUSOIDAL_B = 0.12;
    private static final double SINUSOIDAL_C = 0.2;
    private static final double SINUSOIDAL_D = -0.12;
    private static final double SINUSOIDAL_E = 0.65;
    private static final double SINUSOIDAL_F = 0.1;

    private static final double SPHERICAL_A = 0.7;
    private static final double SPHERICAL_B = 0.1;
    private static final double SPHERICAL_C = 0.0;
    private static final double SPHERICAL_D = 0.0;
    private static final double SPHERICAL_E = 0.7;
    private static final double SPHERICAL_F = -0.1;

    private static final double SWIRL_A = 0.6;
    private static final double SWIRL_B = 0.15;
    private static final double SWIRL_C = -0.1;
    private static final double SWIRL_D = -0.15;
    private static final double SWIRL_E = 0.6;
    private static final double SWIRL_F = 0.0;

    private static final int RED_COLOR = 0xFF5533;
    private static final int GREEN_COLOR = 0x33CC88;
    private static final int BLUE_COLOR = 0x6688FF;
    private static final int PURPLE_COLOR = 0xAA66DD;

    private static final double DEFAULT_WEIGHT = 1.0;

    public RenderConfig {
        if (width <= 0) {
            throw new IllegalArgumentException("Width must be positive");
        }
        if (height <= 0) {
            throw new IllegalArgumentException("Height must be positive");
        }
        if (iterationCount <= 0) {
            throw new IllegalArgumentException("Iteration count must be positive");
        }
        if (output == null || !output.toLowerCase().endsWith(".png")) {
            throw new IllegalArgumentException("Output file must have .png extension");
        }
        if (functions == null || functions.isEmpty()) {
            throw new IllegalArgumentException("Functions must not be empty");
        }
        functions = List.copyOf(functions);
    }

    public static RenderConfig defaults() {
        List<FlameFunction> functions = List.of(
                new FlameFunction(
                        new AffineTransform(LINEAR_A, LINEAR_B, LINEAR_C, LINEAR_D, LINEAR_E, LINEAR_F),
                        Variation.LINEAR,
                        DEFAULT_WEIGHT,
                        RED_COLOR),
                new FlameFunction(
                        new AffineTransform(
                                SINUSOIDAL_A, SINUSOIDAL_B, SINUSOIDAL_C, SINUSOIDAL_D, SINUSOIDAL_E, SINUSOIDAL_F),
                        Variation.SINUSOIDAL,
                        DEFAULT_WEIGHT,
                        GREEN_COLOR),
                new FlameFunction(
                        new AffineTransform(
                                SPHERICAL_A, SPHERICAL_B, SPHERICAL_C, SPHERICAL_D, SPHERICAL_E, SPHERICAL_F),
                        Variation.SPHERICAL,
                        DEFAULT_WEIGHT,
                        BLUE_COLOR),
                new FlameFunction(
                        new AffineTransform(SWIRL_A, SWIRL_B, SWIRL_C, SWIRL_D, SWIRL_E, SWIRL_F),
                        Variation.SWIRL,
                        DEFAULT_WEIGHT,
                        PURPLE_COLOR));

        return new RenderConfig(
                DEFAULT_WIDTH, DEFAULT_HEIGHT, DEFAULT_ITERATIONS, DEFAULT_SEED, "result.png", functions);
    }
}
