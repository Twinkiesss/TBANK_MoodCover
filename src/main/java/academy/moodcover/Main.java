package academy.moodcover;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

public final class Main {

    private static final String BENCHMARK_COMMAND = "benchmark";
    private static final String BATCH_COMMAND = "batch";

    private static final String CONFIG_OPTION = "--config";
    private static final String THREADS_OPTION = "--threads";
    private static final String OUTPUT_OPTION = "--output";
    private static final String SYMMETRY_OPTION = "--symmetry";
    private static final String PUBLISH_OPTION = "--publish-dir";
    private static final String COUNT_OPTION = "--count";
    private static final String OUTPUT_DIR_OPTION = "--output-dir";

    private static final String DEFAULT_BENCHMARK_OUTPUT = "benchmark.md";
    private static final String DEFAULT_BATCH_DIRECTORY = "batch-output";
    private static final int DEFAULT_BATCH_COUNT = 3;
    private static final int DEFAULT_SYMMETRY = 1;

    private Main() {}

    public static void main(String[] args) {
        try {
            if (args.length > 0 && BENCHMARK_COMMAND.equals(args[0])) {
                runBenchmark(args);
            } else if (args.length > 0 && BATCH_COMMAND.equals(args[0])) {
                runBatch(args);
            } else {
                runRenderer(args);
            }
        } catch (IOException | IllegalArgumentException | IllegalStateException exception) {
            System.err.println("Error: " + exception.getMessage());
            System.exit(1);
        }
    }

    private static void runRenderer(String[] args) throws IOException {
        RendererOptions options = parseRendererOptions(args);
        RenderConfig config = ConfigLoader.load(options.configArguments());

        System.out.println("MoodCover: starting renderer");
        printConfiguration(config);
        System.out.println("Symmetry level: " + options.symmetryLevel());

        BufferedImage image = Renderer.render(
                config,
                new Random(config.seed()),
                percentage -> System.out.println("Progress: " + percentage + "%"),
                options.symmetryLevel());

        Path output = Path.of(config.output());
        Path parent = output.toAbsolutePath().getParent();

        if (parent != null) {
            Files.createDirectories(parent);
        }

        ImageBuilder.savePng(image, output);
        System.out.println("Image successfully saved: " + config.output());

        if (!options.publishDirectory().isBlank()) {
            Path index = BonusPublisher.publish(
                    output, config, Path.of(options.publishDirectory()), options.symmetryLevel());

            System.out.println("Publication created: " + index.toAbsolutePath());
        }
    }

    private static RendererOptions parseRendererOptions(String[] args) {
        List<String> configArguments = new ArrayList<>();
        int symmetry = DEFAULT_SYMMETRY;
        String publishDirectory = "";
        int index = 0;

        while (index < args.length) {
            String argument = args[index];

            if (SYMMETRY_OPTION.equals(argument)) {
                symmetry = parsePositiveInteger(requireValue(args, index + 1, argument), argument);
                index += 2;
            } else if (PUBLISH_OPTION.equals(argument)) {
                publishDirectory = requireValue(args, index + 1, argument);
                index += 2;
            } else {
                configArguments.add(argument);

                if (argument.startsWith("--") && index + 1 < args.length && !args[index + 1].startsWith("--")) {
                    configArguments.add(args[index + 1]);
                    index += 2;
                } else {
                    index++;
                }
            }
        }

        return new RendererOptions(configArguments.toArray(String[]::new), symmetry, publishDirectory);
    }

    private static void runBenchmark(String[] args) throws IOException {
        BenchmarkOptions options = parseBenchmarkOptions(args);
        List<String> configArguments = new ArrayList<>();

        if (!options.configPath().isBlank()) {
            configArguments.add(CONFIG_OPTION);
            configArguments.add(options.configPath());
        }

        RenderConfig config = ConfigLoader.load(configArguments.toArray(String[]::new));

        System.out.println("MoodCover: benchmark started");
        printConfiguration(config);
        System.out.println("Thread counts: " + options.threadCounts());

        String report = BenchmarkRunner.run(
                config,
                options.threadCounts().stream().mapToInt(Integer::intValue).toArray(),
                Path.of(options.output()));

        System.out.println(report);
        System.out.println("Benchmark report saved: " + options.output());
    }

    private static BenchmarkOptions parseBenchmarkOptions(String[] args) {
        String configPath = "";
        String output = DEFAULT_BENCHMARK_OUTPUT;

        List<Integer> threadCounts =
                Arrays.stream(BenchmarkRunner.defaultThreadCounts()).boxed().toList();

        int index = 1;

        while (index < args.length) {
            String argument = args[index];
            String value = requireValue(args, index + 1, argument);

            if (CONFIG_OPTION.equals(argument)) {
                configPath = value;
            } else if (THREADS_OPTION.equals(argument)) {
                threadCounts = parseThreadCounts(value);
            } else if (OUTPUT_OPTION.equals(argument)) {
                output = value;
            } else {
                throw new IllegalArgumentException("Unknown benchmark option: " + argument);
            }

            index += 2;
        }

        return new BenchmarkOptions(configPath, threadCounts, output);
    }

    private static void runBatch(String[] args) throws IOException {
        BatchOptions options = parseBatchOptions(args);
        RenderConfig config = ConfigLoader.load(options.configArguments().toArray(String[]::new));

        System.out.println("MoodCover: batch generation started");
        printConfiguration(config);
        System.out.println("Images to generate: " + options.count());
        System.out.println("Symmetry level: " + options.symmetryLevel());

        List<Path> generated = BatchRunner.generate(
                config, options.count(), Path.of(options.outputDirectory()), options.symmetryLevel());

        System.out.println("Batch completed. Generated images: " + generated.size());
    }

    private static BatchOptions parseBatchOptions(String[] args) {
        int count = DEFAULT_BATCH_COUNT;
        int symmetry = DEFAULT_SYMMETRY;
        String outputDirectory = DEFAULT_BATCH_DIRECTORY;

        List<String> configArguments = new ArrayList<>();
        int index = 1;

        while (index < args.length) {
            String argument = args[index];

            if (COUNT_OPTION.equals(argument)) {
                count = parsePositiveInteger(requireValue(args, index + 1, argument), argument);
                index += 2;
            } else if (OUTPUT_DIR_OPTION.equals(argument)) {
                outputDirectory = requireValue(args, index + 1, argument);
                index += 2;
            } else if (SYMMETRY_OPTION.equals(argument)) {
                symmetry = parsePositiveInteger(requireValue(args, index + 1, argument), argument);
                index += 2;
            } else {
                configArguments.add(argument);

                if (argument.startsWith("--") && index + 1 < args.length && !args[index + 1].startsWith("--")) {
                    configArguments.add(args[index + 1]);
                    index += 2;
                } else {
                    index++;
                }
            }
        }

        return new BatchOptions(count, outputDirectory, symmetry, configArguments);
    }

    private static int parsePositiveInteger(String value, String option) {
        int result;

        try {
            result = Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Invalid number for " + option + ": " + value, exception);
        }

        if (result <= 0) {
            throw new IllegalArgumentException(option + " must be positive");
        }

        return result;
    }

    private static String requireValue(String[] args, int index, String option) {
        if (index >= args.length || args[index].isBlank()) {
            throw new IllegalArgumentException("Missing value for " + option);
        }

        return args[index];
    }

    private static List<Integer> parseThreadCounts(String value) {
        String[] parts = value.split(",");
        List<Integer> result = new ArrayList<>();

        for (String part : parts) {
            int count;

            try {
                count = Integer.parseInt(part.trim());
            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException("Invalid thread count: " + part, exception);
            }

            if (count <= 0) {
                throw new IllegalArgumentException("Thread count must be positive");
            }

            result.add(count);
        }

        return List.copyOf(result);
    }

    private static void printConfiguration(RenderConfig config) {
        System.out.println("Resolution: " + config.width() + "x" + config.height());
        System.out.println("Iterations: " + config.iterationCount());
        System.out.println("Seed: " + config.seed());
        System.out.println("Threads: " + config.threads());
        System.out.println("Preset: " + config.preset());
        System.out.println("Palette: " + config.palette());
    }

    private record RendererOptions(String[] configArguments, int symmetryLevel, String publishDirectory) {}

    private record BenchmarkOptions(String configPath, List<Integer> threadCounts, String output) {}

    private record BatchOptions(int count, String outputDirectory, int symmetryLevel, List<String> configArguments) {}
}
