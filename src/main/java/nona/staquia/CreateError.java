package nona.staquia;

/**
 * Why a configuration was rejected: the error of {@code Staquia.tryCreate}, and the {@link CreateException#error()}
 * of {@code Staquia.create}. The checks are cheap and run once, when the system is created, so every system that exists
 * is valid. The same rules and messages as the JavaScript, Rust, Python and C# libraries.
 *
 * @param kind    which rule the configuration breaks
 * @param message what failed and how to fix it
 */
public record CreateError(Kind kind, String message) implements StaquiaError {

    /** Why a configuration was rejected. */
    public enum Kind {
        /** The characters are not {@code zero < first <= last}. */
        ORDER,

        /**
         * A character above {@code U+FFFF} (a surrogate pair), a lone surrogate, or a range that includes the
         * surrogates ({@code U+D800} to {@code U+DFFF}).
         */
        CHARACTER,

        /** {@code ln} or {@code lz} below {@code 1}, or {@code ln + lz} above {@code 32}. */
        LENGTH,

        /** The threshold factor is not a number from {@code 0} to {@code 1}. */
        THRESHOLD,

        /** A character set without the zero and at least one digit. */
        FEW_CHARACTERS,

        /** The characters of a set are not sorted by their code, or one repeats. */
        UNSORTED,

        /** The noise doesn't leave 2 digits of {@code lz} for the order. */
        NOISE,
    }

    static CreateError order(char zero, char first, char last) {
        return new CreateError(Kind.ORDER, "The characters must be zero < first <= last (got '" + zero + "', '" + first
                + "', '" + last + "').");
    }

    static CreateError character(int codePoint) {
        return new CreateError(Kind.CHARACTER, String.format("The character U+%04X can't be used: use characters up to"
                + " U+FFFF and leave the surrogates (U+D800 to U+DFFF) out of the range.", codePoint));
    }

    static CreateError length(int ln, int lz) {
        return new CreateError(Kind.LENGTH, "The lengths must be ln >= 1, lz >= 1 and ln + lz <= " + Staquia.LENGTH_LIMIT
                + " (got ln = " + ln + ", lz = " + lz + ").");
    }

    static CreateError threshold(double factor) {
        return new CreateError(Kind.THRESHOLD, "The threshold factor must be from 0 to 1 (got " + Texts.number(factor)
                + ").");
    }

    static CreateError fewCharacters(int count) {
        return new CreateError(Kind.FEW_CHARACTERS, "A character set needs the zero and at least one digit (got " + count
                + " characters).");
    }

    static CreateError unsorted(int index) {
        return new CreateError(Kind.UNSORTED, "The characters of a set must be sorted by their code without repeating any"
                + " (the character at index " + index + " is not greater than the one before it).");
    }

    static CreateError noiseRoom(int lz, Noise noise) {
        var digits = NoiseLevels.digits(noise);
        return new CreateError(Kind.NOISE, "The noise '" + NoiseLevels.name(noise) + "' takes " + digits
                + " digits of lz, which must leave at least 2 for the order: lz >= " + (digits + 2) + " (got lz = " + lz
                + ").");
    }

    /** {@return the {@link #message()}} */
    @Override
    public String toString() {
        return message;
    }
}
