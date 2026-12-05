package nona.staquia;

/** The random digits of each {@link Noise} level. */
final class NoiseLevels {
    private NoiseLevels() {
    }

    /** {@return the random digits of a level: 0, 1 or 2} ({@code lr} of the number system) */
    static int digits(Noise noise) {
        return switch (noise) {
            case LOW -> 1;
            case HIGH -> 2;
            case OFF -> 0;
        };
    }

    /** {@return the name of a level in the messages, the same in every language: {@code off}, {@code low} or {@code high}} */
    static String name(Noise noise) {
        return switch (noise) {
            case LOW -> "low";
            case HIGH -> "high";
            case OFF -> "off";
        };
    }
}
