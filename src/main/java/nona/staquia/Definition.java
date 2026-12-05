package nona.staquia;

/**
 * The checks of a system configuration, run once when a system is created: the same rules, order and messages as the
 * other languages.
 */
final class Definition {
    private static final int SURROGATE_START = 0xD800;
    private static final int SURROGATE_END = 0xDFFF;

    private Definition() {
    }

    /**
     * The characters of a range: {@code zero < first <= last}, none a surrogate, and the range from {@code first} to
     * {@code last} without the surrogates. {@return the error, or {@code null}}
     */
    static CreateError verifyRange(char zero, char first, char last) {
        for (var character : new char[] {zero, first, last}) {
            if (Character.isSurrogate(character)) {
                return CreateError.character(character);
            }
        }
        if (!(zero < first && first <= last)) {
            return CreateError.order(zero, first, last);
        }
        // Surrogates are not characters, they can't be digits
        return first <= SURROGATE_END && last >= SURROGATE_START ? CreateError.character(last) : null;
    }

    /**
     * The characters of a set: the zero followed by every digit, sorted by their code without repeating any, all up to
     * {@code U+FFFF}. Counted by code point, like JavaScript. {@return the error, or {@code null}}
     */
    static CreateError verifySet(String characters) {
        var points = (characters == null ? "" : characters).codePoints().toArray();
        if (points.length < 2) {
            return CreateError.fewCharacters(points.length);
        }
        for (var index = 1; index < points.length; index++) {
            if (points[index] <= points[index - 1]) {
                return CreateError.unsorted(index);
            }
        }
        for (var point : points) {
            if (point > Character.MAX_VALUE || point >= SURROGATE_START && point <= SURROGATE_END) {
                return CreateError.character(point);
            }
        }
        return null;
    }

    /**
     * The signature of a valid set: the characters as a range when the digits are consecutive, so their positions are
     * compatible with the range's.
     */
    static Signature setSignature(String characters, int ln) {
        var consecutive = true;
        for (var index = 2; index < characters.length() && consecutive; index++) {
            consecutive = characters.charAt(index) == characters.charAt(index - 1) + 1;
        }
        var last = characters.charAt(characters.length() - 1);
        return new Signature(characters.charAt(0), characters.charAt(1), last, ln, consecutive ? null : characters);
    }

    /**
     * The lengths ({@code ln} and {@code lz} at least {@code 1}, {@code ln + lz} at most
     * {@link Staquia#LENGTH_LIMIT}) and the threshold factor (from {@code 0} to {@code 1}).
     */
    static CreateError verifyLengths(int ln, int lz, double threshold) {
        if (ln < 1 || lz < 1 || ln + lz > Staquia.LENGTH_LIMIT) {
            return CreateError.length(ln, lz);
        }
        return threshold >= 0 && threshold <= 1 ? null : CreateError.threshold(threshold);
    }

    /** The noise (after the lengths): its digits, taken from {@code lz}, leave 2 for the order. */
    static CreateError verifyNoise(int lz, Noise noise) {
        var digits = NoiseLevels.digits(noise);
        return digits > 0 && lz < digits + 2 ? CreateError.noiseRoom(lz, noise) : null;
    }

    /** {@return the length that reaches the threshold, {@code ceil((1 - threshold) * lmax)}} */
    static int thresholdLength(int ln, int lz, double threshold) {
        return (int) Math.ceil((1 - threshold) * (ln + lz));
    }
}
