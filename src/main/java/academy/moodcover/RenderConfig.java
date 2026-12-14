package academy.moodcover;

import java.util.List;

public record RenderConfig(
        int width,
        int height,
        int iterationCount,
        long seed,
        String output,
        List<FlameFunction> functions,
        int threads,
        String preset,
        String palette) {

    public RenderConfig(
            int width, int height, int iterationCount, long seed, String output, List<FlameFunction> functions) {
        this(width, height, iterationCount, seed, output, functions, 1, "chill", "warm");
    }

    public RenderConfig {
        if (width <= 0) {
            throw new IllegalArgumentException("Width must be positive");
        }
        if (height <= 0) {
            throw new IllegalArgumentException("Height must be positive");
        }
        if (iterationCount <= 0) {
            throw new IllegalArgumentException("Iterations must be positive");
        }
        if (threads <= 0) {
            throw new IllegalArgumentException("Threads must be positive");
        }
        if (output == null || !output.toLowerCase().endsWith(".png")) {
            throw new IllegalArgumentException("Output file must have .png extension");
        }
        if (functions == null || functions.isEmpty()) {
            throw new IllegalArgumentException("Functions must not be empty");
        }
        if (preset == null || palette == null) {
            throw new IllegalArgumentException("Preset and palette must not be null");
        }

        functions = List.copyOf(functions);
    }

    public static RenderConfig defaults() {
        return Preset.create("chill", "warm");
    }
}
