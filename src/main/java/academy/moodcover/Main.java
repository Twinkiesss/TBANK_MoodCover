package academy.moodcover;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

public final class Main {

    private static final String BENCHMARK_COMMAND = "benchmark";
    private static final String CONFIG_OPTION = "--config";
    private static final String THREADS_OPTION = "--threads";
    private static final String OUTPUT_OPTION = "--output";
    private static final String DEFAULT_BENCHMARK_OUTPUT = "benchmark.md";

    private Main() {}

    public static void main(String[] args) {
        try {
<<<<<<< HEAD
            if (args.length > 0 && BENCHMARK_COMMAND.equals(args[0])) {
                runBenchmark(args);
            } else {
                runRenderer(args);
            }
        } catch (IOException | IllegalArgumentException | IllegalStateException exception) {
=======
            RenderConfig config = ConfigLoader.load(args);

            System.out.println("MoodCover: starting renderer");
            System.out.println("Resolution: " + config.width() + "x" + config.height());
            System.out.println("Iterations: " + config.iterationCount());
            System.out.println("Seed: " + config.seed());
            System.out.println("Threads: " + config.threads());
            System.out.println("Preset: " + config.preset());
            System.out.println("Palette: " + config.palette());

            BufferedImage image = Renderer.render(
                    config,
                    new Random(config.seed()),
                    percentage -> System.out.println("Progress: " + percentage + "%"));

            ImageBuilder.savePng(image, Path.of(config.output()));

            System.out.println("Image successfully saved: " + config.output());
        } catch (IOException | IllegalArgumentException exception) {
>>>>>>> feature/mr2-config-cli
            System.err.println("Error: " + exception.getMessage());
            System.exit(1);
        }
    }

    private static void runRenderer(String[] args) throws IOException {
        RenderConfig config = ConfigLoader.load(args);

        System.out.println("MoodCover: starting renderer");
        printConfiguration(config);

        BufferedImage image = Renderer.render(
                config, new Random(config.seed()), percentage -> System.out.println("Progress: " + percentage + "%"));

        ImageBuilder.savePng(image, Path.of(config.output()));
        System.out.println("Image successfully saved: " + config.output());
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

        for (int index = 1; index < args.length; index += 2) {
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
        }

        return new BenchmarkOptions(configPath, threadCounts, output);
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

    private record BenchmarkOptions(String configPath, List<Integer> threadCounts, String output) {}
}
