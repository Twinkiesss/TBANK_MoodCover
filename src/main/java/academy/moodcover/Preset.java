package academy.moodcover;

import java.util.ArrayList;
import java.util.List;

public final class Preset {

    private Preset() {}

    public static RenderConfig create(String presetName, String paletteName) {
        String normalizedPreset = presetName.toLowerCase(java.util.Locale.ROOT);
        Palette palette = Palette.fromName(paletteName);

        List<FlameFunction> functions = new ArrayList<>();
        int iterations = 2500;

        switch (normalizedPreset) {
            case "chill" -> {
                functions.add(function(Variation.SWIRL, 1.0, palette.color(0)));
                functions.add(function(Variation.HORSESHOE, 0.8, palette.color(1)));
                functions.add(function(Variation.SPHERICAL, 0.6, palette.color(2)));
                functions.add(function(Variation.SINUSOIDAL, 0.4, palette.color(3)));
            }
            case "energy" -> {
                functions.add(function(Variation.SWIRL, 1.0, palette.color(0)));
                functions.add(function(Variation.HORSESHOE, 1.2, palette.color(1)));
                functions.add(function(Variation.LINEAR, 0.8, palette.color(2)));
                iterations = 3500;
            }
            case "focus" -> {
                functions.add(function(Variation.LINEAR, 1.0, palette.color(0)));
                functions.add(function(Variation.SPHERICAL, 0.7, palette.color(1)));
                functions.add(function(Variation.SINUSOIDAL, 0.5, palette.color(2)));
                iterations = 3000;
            }
            case "party" -> {
                functions.add(function(Variation.SWIRL, 1.0, palette.color(0)));
                functions.add(function(Variation.HORSESHOE, 1.0, palette.color(1)));
                functions.add(function(Variation.SINUSOIDAL, 1.0, palette.color(2)));
                functions.add(function(Variation.SPHERICAL, 1.0, palette.color(3)));
                iterations = 5000;
            }
            default -> throw new IllegalArgumentException("Unknown preset: " + presetName);
        }

        return new RenderConfig(
                1920,
                1080,
                iterations,
                5L,
                "result.png",
                functions,
                1,
                normalizedPreset,
                paletteName.toLowerCase(java.util.Locale.ROOT));
    }

    private static FlameFunction function(Variation variation, double weight, int color) {
        return new FlameFunction(new AffineTransform(0.5, 0.0, 0.0, 0.0, 0.5, 0.0), variation, weight, color);
    }
}
