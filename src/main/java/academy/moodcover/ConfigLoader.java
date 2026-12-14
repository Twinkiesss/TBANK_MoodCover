package academy.moodcover;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import org.jspecify.annotations.Nullable;
import picocli.CommandLine;

public final class ConfigLoader {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final int AFFINE_PARAMETER_COUNT = 6;
    private static final int AFFINE_A_INDEX = 0;
    private static final int AFFINE_B_INDEX = 1;
    private static final int AFFINE_C_INDEX = 2;
    private static final int AFFINE_D_INDEX = 3;
    private static final int AFFINE_E_INDEX = 4;
    private static final int AFFINE_F_INDEX = 5;

    private ConfigLoader() {}

    @CommandLine.Command(name = "mood-cover", mixinStandardHelpOptions = true)
    @Getter
    private static final class Options {

        @Nullable
        @CommandLine.Option(names = "--width")
        private Integer width;

        @Nullable
        @CommandLine.Option(names = "--height")
        private Integer height;

        @Nullable
        @CommandLine.Option(names = "--iterations")
        private Integer iterations;

        @Nullable
        @CommandLine.Option(names = "--seed")
        private Long seed;

        @Nullable
        @CommandLine.Option(names = "--threads")
        private Integer threads;

        @Nullable
        @CommandLine.Option(names = "--output")
        private String output;

        @Nullable
        @CommandLine.Option(names = "--config")
        private String config;

        @Nullable
        @CommandLine.Option(names = "--preset")
        private String preset;

        @Nullable
        @CommandLine.Option(names = "--palette")
        private String palette;

        @Nullable
        @CommandLine.Option(names = "--functions")
        private String functions;

        @Nullable
        @CommandLine.Option(names = "--affine-params")
        private String affineParams;
    }

    public static RenderConfig load(String[] args) throws IOException {
        Options options = parseOptions(args);
        RenderConfig base = loadBase(options);

        String selectedPreset = options.getPreset() == null ? base.preset() : options.getPreset();
        String selectedPalette = options.getPalette() == null ? base.palette() : options.getPalette();

        RenderConfig presetDefaults = Preset.create(selectedPreset, selectedPalette);
        boolean cliPresetSpecified = options.getPreset() != null;

        int width = resolveInteger(options.getWidth(), cliPresetSpecified ? presetDefaults.width() : base.width());

        int height = resolveInteger(options.getHeight(), cliPresetSpecified ? presetDefaults.height() : base.height());

        int iterations = resolveIterations(options, base, presetDefaults);

        long seed = resolveLong(options.getSeed(), base.seed());
        String output = resolveString(options.getOutput(), base.output());
        int threads = resolveInteger(options.getThreads(), base.threads());

        List<FlameFunction> functions = resolveFunctions(options, base, presetDefaults, selectedPalette);

        return new RenderConfig(
                width, height, iterations, seed, output, functions, threads, selectedPreset, selectedPalette);
    }

    private static Options parseOptions(String[] args) {
        Options options = new Options();
        CommandLine commandLine = new CommandLine(options);

        try {
            commandLine.parseArgs(args);
        } catch (CommandLine.ParameterException exception) {
            throw new IllegalArgumentException(exception.getMessage(), exception);
        }

        return options;
    }

    private static RenderConfig loadBase(Options options) throws IOException {
        if (options.getConfig() != null) {
            return readJson(Path.of(options.getConfig()));
        }

        String preset = options.getPreset() == null ? "chill" : options.getPreset();
        String palette = options.getPalette() == null ? "warm" : options.getPalette();

        return Preset.create(preset, palette);
    }

    private static int resolveInteger(@Nullable Integer value, int fallback) {
        return value == null ? fallback : value;
    }

    private static long resolveLong(@Nullable Long value, long fallback) {
        return value == null ? fallback : value;
    }

    private static String resolveString(@Nullable String value, String fallback) {
        return value == null ? fallback : value;
    }

    private static int resolveIterations(Options options, RenderConfig base, RenderConfig presetDefaults) {

        if (options.getIterations() != null) {
            return options.getIterations();
        }

        if (options.getPreset() != null) {
            return presetDefaults.iterationCount();
        }

        return base.iterationCount();
    }

    private static List<FlameFunction> resolveFunctions(
            Options options, RenderConfig base, RenderConfig presetDefaults, String paletteName) {

        if (options.getFunctions() != null) {
            return parseFunctions(options.getFunctions(), paletteName, options.getAffineParams());
        }

        List<FlameFunction> functions;

        if (options.getPreset() != null) {
            functions = presetDefaults.functions();
        } else {
            functions = applyPalette(base.functions(), paletteName);
        }

        if (options.getAffineParams() != null) {
            return applyAffineParams(functions, options.getAffineParams());
        }

        return functions;
    }

    private static List<FlameFunction> applyPalette(List<FlameFunction> functions, String paletteName) {

        Palette palette = Palette.fromName(paletteName);
        List<FlameFunction> recolored = new ArrayList<>();

        for (int index = 0; index < functions.size(); index++) {
            FlameFunction function = functions.get(index);

            recolored.add(new FlameFunction(
                    function.affine(), function.variation(), function.weight(), palette.color(index)));
        }

        return List.copyOf(recolored);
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
            @Nullable JsonNode functionsNode, @Nullable JsonNode affineNode, String paletteName) {

        if (functionsNode == null || !functionsNode.isArray() || functionsNode.isEmpty()) {
            throw new IllegalArgumentException("Functions must not be empty");
        }

        Palette palette = Palette.fromName(paletteName);
        List<FlameFunction> functions = new ArrayList<>();

        for (int index = 0; index < functionsNode.size(); index++) {
            JsonNode node = functionsNode.get(index);

            String name = text(node, "name", "");
            double weight = number(node, "weight", 1.0);

            Variation variation = Variation.fromName(name);
            AffineTransform affine = resolveJsonAffine(affineNode, index);

            functions.add(new FlameFunction(affine, variation, weight, palette.color(index)));
        }

        return List.copyOf(functions);
    }

    private static AffineTransform resolveJsonAffine(@Nullable JsonNode affineNode, int index) {

        if (affineNode != null && affineNode.isArray() && !affineNode.isEmpty()) {
            return readAffine(affineNode.get(index % affineNode.size()));
        }

        return identityAffine();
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

        for (int index = 0; index < entries.length; index++) {
            FlameFunction function =
                    parseFunctionEntry(entries[index], affines.get(index % affines.size()), palette.color(index));

            functions.add(function);
        }

        return List.copyOf(functions);
    }

    private static FlameFunction parseFunctionEntry(String entry, AffineTransform affine, int color) {

        String[] parts = entry.trim().split(":");

        if (parts.length != 2) {
            throw new IllegalArgumentException("Invalid function format: " + entry);
        }

        Variation variation = Variation.fromName(parts[0]);
        double weight;

        try {
            weight = Double.parseDouble(parts[1]);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Invalid function weight: " + parts[1], exception);
        }

        return new FlameFunction(affine, variation, weight, color);
    }

    private static List<FlameFunction> applyAffineParams(List<FlameFunction> functions, String affineParams) {

        List<AffineTransform> affines = parseAffineParams(affineParams);
        List<FlameFunction> result = new ArrayList<>();

        for (int index = 0; index < functions.size(); index++) {
            FlameFunction function = functions.get(index);

            result.add(new FlameFunction(
                    affines.get(index % affines.size()), function.variation(), function.weight(), function.color()));
        }

        return List.copyOf(result);
    }

    private static List<AffineTransform> parseAffineParams(String value) {
        List<AffineTransform> result = new ArrayList<>();

        for (String entry : value.split(";")) {
            String[] values = entry.trim().split(",");

            if (values.length != AFFINE_PARAMETER_COUNT) {
                throw new IllegalArgumentException("Each affine transform must contain six numbers");
            }

            result.add(parseAffineEntry(values));
        }

        if (result.isEmpty()) {
            throw new IllegalArgumentException("Affine parameters must not be empty");
        }

        return List.copyOf(result);
    }

    private static AffineTransform parseAffineEntry(String[] values) {
        try {
            return new AffineTransform(
                    Double.parseDouble(values[AFFINE_A_INDEX].trim()),
                    Double.parseDouble(values[AFFINE_B_INDEX].trim()),
                    Double.parseDouble(values[AFFINE_C_INDEX].trim()),
                    Double.parseDouble(values[AFFINE_D_INDEX].trim()),
                    Double.parseDouble(values[AFFINE_E_INDEX].trim()),
                    Double.parseDouble(values[AFFINE_F_INDEX].trim()));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Invalid affine parameters", exception);
        }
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
