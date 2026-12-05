package academy.moodcover;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Random;

public final class Main {

    private Main() {}

    public static void main(String[] args) {
        RenderConfig config = RenderConfig.defaults();

        System.out.println("MoodCover: starting renderer");

        try {
            BufferedImage image = Renderer.render(config, new Random(config.seed()));

            Renderer.savePng(image, Path.of(config.output()));

            System.out.println("Image successfully saved: " + config.output());
            System.out.println("Resolution: " + config.width() + "x" + config.height());
            System.out.println("Iterations: " + config.iterationCount());
            System.out.println("Seed: " + config.seed());

        } catch (IOException | IllegalArgumentException exception) {
            System.err.println("Error: " + exception.getMessage());
        }
    }
}
