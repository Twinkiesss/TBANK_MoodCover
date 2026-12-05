package academy.moodcover;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;
import picocli.CommandLine;

public final class ConfigLoader {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private ConfigLoader() {}

    @CommandLine.Command(name = "mood-cover", mixinStandardHelpOptions = true)
    private static class Options {

        @Nullable
        @CommandLine.Option(names = "--width")
        Integer width;

        @Nullable
        @CommandLine.Option(names = "--height")
        Integer height;

        @Nullable
        @CommandLine.Option(names = "--iterations")
        Integer iterations;

        @Nullable
        @CommandLine.Option(names = "--seed")
        Long seed;

        @Nullable
        @CommandLine.Option(names = "--threads")
        Integer threads;

        @Nullable
        @CommandLine.Option(names = "--output")
        String output;

        @Nullable
        @CommandLine.Option(names = "--config")
        String config;

        @Nullable
        @CommandLine.Option(names = "--preset")
        String preset;

        @Nullable
        @CommandLine.Option(names = "--palette")
        String palette;

        @Nullable
        @CommandLine.Option(names = "--functions")
        String functions;

        @Nullable
        @CommandLine.Option(names = "--affine-params")
        String affineParams;
    }

    public static RenderConfig load(String[] args) throws IOException {
        Options options = new Options();
        CommandLine commandLine = new CommandLine(options);

        try {
            commandLine.parseArgs(args);
        } catch (CommandLine.ParameterException exception) {
            throw new IllegalArgumentException(exception.getMessage(), exception);
        }

        RenderConfig base = options.config == null
                ? Preset.create(
                        options.preset == null ? "chill" : options.preset,
                        options.palette == null ? "warm" : options.palette)
                : readJson(Path.of(options.config));

        String selectedPreset = options.preset == null ? base.preset() : options.preset;
        String selectedPalette = options.palette == null ? base.palette() : options.palette;

        RenderConfig presetDefaults = Preset.create(selectedPreset, selectedPalette);

        int width = options.width == null ? base.width() : options.width;
        int height = options.height == null ? base.height() : options.height;
        int iterations = options.iterations == null ? base.iterationCount() : options.iterations;
        long seed = options.seed == null ? base.seed() : options.seed;
        int threads = options.threads == null ? base.threads() : options.threads;
        String output = options.output == null ? base.output() : options.output;

        List<FlameFunction> functions = options.functions == null
                ? base.functions()
                : parseFunctions(options.functions, selectedPalette, options.affineParams);

        if (options.functions == null && options.affineParams != null) {
            functions = applyAffineParams(functions, options.affineParams);
        }

        if (options.config == null && options.preset != null) {
            iterations = options.iterations == null ? presetDefaults.iterationCount() : iterations;
        }

        return new RenderConfig(
                width, height, iterations, seed, output, functions, threads, selectedPreset, selectedPalette);
    }

    private static RenderConfig readJson(Path path) throws IOException {
        JsonNode root;

        try {
            root = MAPPER.readTree(path.toFile());
        } catch (IOException exception) {
            throw new IllegalArgumentException("Invalid JSON configuration: " + exception.getMessage(), exception);
        }

        if (root == null || !root.isObject()) {
            throw new IllegalArgumentException("JSON configuration must be an object");
        }

        String presetName = text(root, "preset", "chill");
        String paletteName = text(root, "palette", "warm");

        RenderConfig defaults = Preset.create(presetName, paletteName);

        int width = integer(root, "width", defaults.width());
        int height = integer(root, "height", defaults.height());
        int iterations = integer(root, "iterations", defaults.iterationCount());
        long seed = longValue(root, "seed", defaults.seed());
        int threads = integer(root, "threads", defaults.threads());
        String output = text(root, "output", defaults.output());

        List<FlameFunction> functions = root.has("functions")
                ? parseJsonFunctions(root.get("functions"), root.get("affineParams"), paletteName)
                : defaults.functions();

        return new RenderConfig(width, height, iterations, seed, output, functions, threads, presetName, paletteName);
    }

    private static List<FlameFunction> parseJsonFunctions(
            JsonNode functionsNode, @Nullable JsonNode affineNode, String paletteName) {

        if (functionsNode == null || !functionsNode.isArray() || functionsNode.isEmpty()) {
            throw new IllegalArgumentException("Functions must not be empty");
        }

        Palette palette = Palette.fromName(paletteName);
        List<FlameFunction> functions = new ArrayList<>();
        int index = 0;

        for (JsonNode node : functionsNode) {
            String name = text(node, "name", "");
            double weight = number(node, "weight", 1.0);
            Variation variation = Variation.fromName(name);

            AffineTransform affine = affineNode != null && affineNode.isArray() && !affineNode.isEmpty()
                    ? readAffine(affineNode.get(index % affineNode.size()))
                    : identityAffine();

            functions.add(new FlameFunction(affine, variation, weight, palette.color(index)));
            index++;
        }

        return List.copyOf(functions);
    }

    private static List<FlameFunction> parseFunctions(String value, String paletteName, @Nullable String affineParams) {

        if (value.isBlank()) {
            throw new IllegalArgumentException("Functions must not be empty");
        }

        String[] entries = value.split(",");
        Palette palette = Palette.fromName(paletteName);
        List<FlameFunction> functions = new ArrayList<>();

        List<AffineTransform> affines =
                affineParams == null ? List.of(identityAffine()) : parseAffineParams(affineParams);

        for (int i = 0; i < entries.length; i++) {
            String[] parts = entries[i].trim().split(":");

            if (parts.length != 2) {
                throw new IllegalArgumentException("Invalid function format: " + entries[i]);
            }

            Variation variation = Variation.fromName(parts[0]);
            double weight;

            try {
                weight = Double.parseDouble(parts[1]);
            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException("Invalid function weight: " + parts[1]);
            }

            functions.add(new FlameFunction(affines.get(i % affines.size()), variation, weight, palette.color(i)));
        }

        return List.copyOf(functions);
    }

    private static List<FlameFunction> applyAffineParams(List<FlameFunction> functions, String affineParams) {

        List<AffineTransform> affines = parseAffineParams(affineParams);
        List<FlameFunction> result = new ArrayList<>();

        for (int i = 0; i < functions.size(); i++) {
            FlameFunction function = functions.get(i);
            result.add(new FlameFunction(
                    affines.get(i % affines.size()), function.variation(), function.weight(), function.color()));
        }

        return List.copyOf(result);
    }

    private static List<AffineTransform> parseAffineParams(String value) {
        List<AffineTransform> result = new ArrayList<>();

        for (String entry : value.split(";")) {
            String[] values = entry.trim().split(",");

            if (values.length != 6) {
                throw new IllegalArgumentException("Each affine transform must contain six numbers");
            }

            try {
                result.add(new AffineTransform(
                        Double.parseDouble(values[0].trim()),
                        Double.parseDouble(values[1].trim()),
                        Double.parseDouble(values[2].trim()),
                        Double.parseDouble(values[3].trim()),
                        Double.parseDouble(values[4].trim()),
                        Double.parseDouble(values[5].trim())));
            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException("Invalid affine parameters");
            }
        }

        if (result.isEmpty()) {
            throw new IllegalArgumentException("Affine parameters must not be empty");
        }

        return List.copyOf(result);
    }

    private static AffineTransform readAffine(JsonNode node) {
        return new AffineTransform(
                number(node, "a", 1.0),
                number(node, "b", 0.0),
                number(node, "c", 0.0),
                number(node, "d", 0.0),
                number(node, "e", 1.0),
                number(node, "f", 0.0));
    }

    private static AffineTransform identityAffine() {
        return new AffineTransform(1.0, 0.0, 0.0, 0.0, 1.0, 0.0);
    }

    private static String text(JsonNode node, String field, String fallback) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? fallback : value.asText();
    }

    private static int integer(JsonNode node, String field, int fallback) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? fallback : value.asInt();
    }

    private static long longValue(JsonNode node, String field, long fallback) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? fallback : value.asLong();
    }

    private static double number(JsonNode node, String field, double fallback) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? fallback : value.asDouble();
    }
}
