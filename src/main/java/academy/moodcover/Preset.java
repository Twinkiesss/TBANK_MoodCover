package academy.moodcover;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class Preset {

    private static final int DEFAULT_WIDTH = 1920;
    private static final int DEFAULT_HEIGHT = 1080;
    private static final int CHILL_ITERATIONS = 2500;
    private static final int ENERGY_ITERATIONS = 3500;
    private static final int FOCUS_ITERATIONS = 3000;
    private static final int PARTY_ITERATIONS = 5000;
    private static final long DEFAULT_SEED = 5L;

    private static final double HORSESHOE_CHILL_WEIGHT = 0.8;
    private static final double SPHERICAL_CHILL_WEIGHT = 0.6;
    private static final double SINUSOIDAL_CHILL_WEIGHT = 0.4;
    private static final double HORSESHOE_ENERGY_WEIGHT = 1.2;
    private static final double LINEAR_ENERGY_WEIGHT = 0.8;
    private static final double SPHERICAL_FOCUS_WEIGHT = 0.7;
    private static final double SINUSOIDAL_FOCUS_WEIGHT = 0.5;
    private static final double AFFINE_SCALE = 0.5;

    private Preset() {}

    public static RenderConfig create(String presetName, String paletteName) {
        String normalizedPreset = presetName.toLowerCase(Locale.ROOT);
        Palette palette = Palette.fromName(paletteName);
        List<FlameFunction> functions = new ArrayList<>();
        int iterations = CHILL_ITERATIONS;

        switch (normalizedPreset) {
            case "chill" -> {
                addFunction(functions, Variation.SWIRL, 1.0, palette);
                addFunction(functions, Variation.HORSESHOE, HORSESHOE_CHILL_WEIGHT, palette);
                addFunction(functions, Variation.SPHERICAL, SPHERICAL_CHILL_WEIGHT, palette);
                addFunction(functions, Variation.SINUSOIDAL, SINUSOIDAL_CHILL_WEIGHT, palette);
            }
            case "energy" -> {
                addFunction(functions, Variation.SWIRL, 1.0, palette);
                addFunction(functions, Variation.HORSESHOE, HORSESHOE_ENERGY_WEIGHT, palette);
                addFunction(functions, Variation.LINEAR, LINEAR_ENERGY_WEIGHT, palette);
                iterations = ENERGY_ITERATIONS;
            }
            case "focus" -> {
                addFunction(functions, Variation.LINEAR, 1.0, palette);
                addFunction(functions, Variation.SPHERICAL, SPHERICAL_FOCUS_WEIGHT, palette);
                addFunction(functions, Variation.SINUSOIDAL, SINUSOIDAL_FOCUS_WEIGHT, palette);
                iterations = FOCUS_ITERATIONS;
            }
            case "party" -> {
                addFunction(functions, Variation.SWIRL, 1.0, palette);
                addFunction(functions, Variation.HORSESHOE, 1.0, palette);
                addFunction(functions, Variation.SINUSOIDAL, 1.0, palette);
                addFunction(functions, Variation.SPHERICAL, 1.0, palette);
                iterations = PARTY_ITERATIONS;
            }
            default -> throw new IllegalArgumentException("Unknown preset: " + presetName);
        }

        return new RenderConfig(
                DEFAULT_WIDTH,
                DEFAULT_HEIGHT,
                iterations,
                DEFAULT_SEED,
                "result.png",
                functions,
                1,
                normalizedPreset,
                paletteName.toLowerCase(Locale.ROOT));
    }

    private static void addFunction(
            List<FlameFunction> functions, Variation variation, double weight, Palette palette) {
        int color = palette.color(functions.size());
        functions.add(function(variation, weight, color));
    }

    private static FlameFunction function(Variation variation, double weight, int color) {
        AffineTransform affine = new AffineTransform(AFFINE_SCALE, 0.0, 0.0, 0.0, AFFINE_SCALE, 0.0);
        return new FlameFunction(affine, variation, weight, color);
    }
}
