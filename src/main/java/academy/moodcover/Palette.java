package academy.moodcover;

import java.util.Locale;

public enum Palette {
    WARM(0xFF5533, 0xFFAA33, 0xFFDD66, 0xCC6633),
    COLD(0x3366FF, 0x33CCFF, 0x6688FF, 0x6633CC),
    NEON(0xFF00FF, 0x00FFFF, 0xAAFF00, 0xFF3366),
    PASTEL(0xFFB3BA, 0xFFDFBA, 0xBAFFC9, 0xBAE1FF),
    MONO(0xFFFFFF, 0xCCCCCC, 0x888888, 0x444444);

    private static final int PALETTE_SIZE = 4;

    private final int first;
    private final int second;
    private final int third;
    private final int fourth;

    Palette(int first, int second, int third, int fourth) {
        this.first = first;
        this.second = second;
        this.third = third;
        this.fourth = fourth;
    }

    public int color(int index) {
        return switch (Math.floorMod(index, PALETTE_SIZE)) {
            case 0 -> first;
            case 1 -> second;
            case 2 -> third;
            default -> fourth;
        };
    }

    public static Palette fromName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Palette must not be empty");
        }

        try {
            return Palette.valueOf(name.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Unknown palette: " + name);
        }
    }
}
