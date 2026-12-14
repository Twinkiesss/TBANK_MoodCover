package academy.moodcover;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Random;

public final class Main {

    private Main() {}

    public static void main(String[] args) {
        try {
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
            System.err.println("Error: " + exception.getMessage());
            System.exit(1);
        }
    }
}
