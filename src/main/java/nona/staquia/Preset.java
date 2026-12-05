package nona.staquia;

/**
 * The ready-made systems. Every one has {@code ln = 5}, {@code lz = 20}, a threshold of 0.15 and low noise, and
 * {@link #create(int, int, double, Noise)} changes them (an invalid change throws a {@link CreateException}). The
 * shortcuts {@link Staquia#alphabet()}, {@link Staquia#ascii()}... create them with the defaults.
 *
 * <pre>{@code
 * var system = Preset.ASCII.create(6, 26, 0.15, Noise.HIGH);
 * }</pre>
 */
public enum Preset {
    /**
     * The zero {@code !} and the characters from {@code °} (U+00B0) to {@code ұ} (U+04B1): base 1027, the shortest
     * positions in characters.
     */
    DEFAULT(null, '!', '°', 'ұ'),

    /** The zero {@code !} and the letters from {@code a} to {@code z}: base 27, readable, the system of the docs. */
    ALPHABET(null, '!', 'a', 'z'),

    /**
     * The zero {@code !} and the printable ASCII from {@code #} to {@code ~} without {@code "}, {@code '}, {@code \}
     * and the backtick: base 90, nothing to escape in JSON, SQL, Java strings or logs.
     */
    ASCII("!#$%&()*+,-./0123456789:;<=>?@ABCDEFGHIJKLMNOPQRSTUVWXYZ[]^_abcdefghijklmnopqrstuvwxyz{|}~", '\0', '\0', '\0'),

    /** The zero {@code -} and the other base64url characters, sorted by their code: base 64, safe in URLs and ids. */
    URL_SAFE("-0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ_abcdefghijklmnopqrstuvwxyz", '\0', '\0', '\0'),

    /**
     * The zero {@code 0}, the digits {@code 1} to {@code 9} and the letters {@code a} to {@code z}: base 36, for
     * case-insensitive collations (spreadsheets, some databases) or alphanumeric keys.
     */
    BASE36("0123456789abcdefghijklmnopqrstuvwxyz", '\0', '\0', '\0');

    /** The length of {@code N} of every preset. */
    public static final int LN = 5;

    /** The max length of {@code Z} of every preset. */
    public static final int LZ = 20;

    /** The threshold factor of every preset. */
    public static final double THRESHOLD = 0.15;

    private final String characters;
    private final char zero;
    private final char first;
    private final char last;

    Preset(String characters, char zero, char first, char last) {
        this.characters = characters;
        this.zero = zero;
        this.first = first;
        this.last = last;
    }

    /** {@return the preset with its lengths and low noise} */
    public Staquia create() {
        return create(LN, LZ, THRESHOLD, Noise.LOW);
    }

    /**
     * {@return the preset with its lengths and this noise}
     *
     * @param noise the random digits
     */
    public Staquia create(Noise noise) {
        return create(LN, LZ, THRESHOLD, noise);
    }

    /**
     * {@return the preset with other lengths and noise}
     *
     * @param ln        the fixed length of {@code N}
     * @param lz        the max length of {@code Z}
     * @param threshold a factor from 0 to 1
     * @param noise     the random digits
     * @throws CreateException the lengths or the noise break a rule
     */
    public Staquia create(int ln, int lz, double threshold, Noise noise) {
        return characters != null
                ? Staquia.fromCharacters(characters, ln, lz, threshold, noise)
                : Staquia.create(zero, first, last, ln, lz, threshold, noise);
    }
}
