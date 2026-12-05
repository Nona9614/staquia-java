package nona.staquia;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * A number system: the digits of its positions and their lengths. It creates and checks positions.
 *
 * <p>Pick a preset ({@link #alphabet()}, {@link #ascii()}, {@link Preset}...) or define your own digits with
 * {@link #create} or {@link #fromCharacters}. An invalid configuration throws a {@link CreateException};
 * {@link #tryCreate} returns it instead, for a configuration from settings or users. Every method that creates a
 * position returns a {@link Result}, with the position or the reason it could not be created. A system is immutable
 * and safe to share between threads; its properties are in {@link StaquiaInfo}, read with {@link #info()}.</p>
 *
 * <pre>{@code
 * var system = Staquia.alphabet(Noise.OFF);
 * switch (system.start()) {
 *     case Result.Ok<Position, PositionError> ok -> System.out.println(ok.value()); // "mmmmm!"
 *     case Result.Err<Position, PositionError> err -> System.out.println(err.error().message());
 * }
 * }</pre>
 */
public final class Staquia implements Forger, Spacer, OverflowVerifier, ConfigurableNoise<Staquia> {
    /** The longest position of every system, {@code ln + lz}: the same limit in every language. */
    public static final int LENGTH_LIMIT = 32;

    private final ComplexSystem system;
    private final boolean deterministic;
    private final Forger forger;

    /** The deterministic twin of a noisy system, created once (the lists space with it). */
    private volatile Staquia twin;

    Staquia(ComplexSystem system, boolean deterministic) {
        this.system = system;
        this.deterministic = deterministic;
        this.forger = Forgers.of(system, deterministic);
    }

    /**
     * {@return a system whose digits are the {@code zero} and every character from {@code first} to {@code last}} (by
     * their code), so its base is {@code last - first + 2}. Without noise.
     *
     * <pre>{@code var system = Staquia.create('!', 'a', 'z', 5, 20, 0.15); // the alphabet, base 27}</pre>
     *
     * @param zero      the character of the zero digit
     * @param first     the character of the digit {@code 1}
     * @param last      the character of the last digit, {@code base - 1}
     * @param ln        the fixed length of {@code N}, used to stack items without making positions longer
     * @param lz        the max length of {@code Z}, used when items are moved between two others
     * @param threshold a factor from 0 to 1: the threshold is reached at the length
     *                  {@code ceil((1 - threshold) * (ln + lz))}
     * @throws CreateException the configuration breaks a rule: {@code zero < first <= last} without surrogates,
     *                         {@code ln} and {@code lz} at least 1 with {@code ln + lz} at most 32, a threshold from 0
     *                         to 1, and a noise that leaves 2 digits of {@code lz}
     */
    public static Staquia create(char zero, char first, char last, int ln, int lz, double threshold) {
        return create(zero, first, last, ln, lz, threshold, Noise.OFF);
    }

    /** {@return like {@link #create(char, char, char, int, int, double)}, with random digits at the end} */
    public static Staquia create(char zero, char first, char last, int ln, int lz, double threshold, Noise noise) {
        return StaquiaFactory.orThrow(tryCreate(zero, first, last, ln, lz, threshold, noise));
    }

    /**
     * {@return like {@link #create}, without throwing: the system, or the {@link CreateError} of a configuration that
     * breaks a rule}. For a configuration from your settings or your users.
     */
    public static Result<Staquia, CreateError> tryCreate(char zero, char first, char last, int ln, int lz,
            double threshold, Noise noise) {
        var error = Definition.verifyRange(zero, first, last);
        return error != null ? Result.err(error) : StaquiaFactory.build(new Signature(zero, first, last, ln, null), lz, threshold, noise);
    }

    /**
     * {@return a system whose digits are these characters}: the zero followed by every digit, sorted by their code
     * without repeating any, all up to {@code U+FFFF}. A set whose digits are consecutive is the same system as
     * {@link #create} with that range, and their positions are compatible. Without noise.
     *
     * <pre>{@code var system = Staquia.fromCharacters("0bcdfghjklmnpqrstvwxyz", 5, 20, 0.15); // no vowels}</pre>
     *
     * @param characters the zero followed by every digit
     * @param ln         the fixed length of {@code N}
     * @param lz         the max length of {@code Z}
     * @param threshold  a factor from 0 to 1
     * @throws CreateException the characters or the lengths break a rule
     */
    public static Staquia fromCharacters(String characters, int ln, int lz, double threshold) {
        return fromCharacters(characters, ln, lz, threshold, Noise.OFF);
    }

    /** {@return like {@link #fromCharacters(String, int, int, double)}, with random digits at the end} */
    public static Staquia fromCharacters(String characters, int ln, int lz, double threshold, Noise noise) {
        return StaquiaFactory.orThrow(tryFromCharacters(characters, ln, lz, threshold, noise));
    }

    /** {@return like {@link #fromCharacters}, without throwing} */
    public static Result<Staquia, CreateError> tryFromCharacters(String characters, int ln, int lz, double threshold,
            Noise noise) {
        var error = Definition.verifySet(characters);
        return error != null ? Result.err(error) : StaquiaFactory.build(Definition.setSignature(characters, ln), lz, threshold, noise);
    }

    /** {@return the {@link Preset#DEFAULT} system, base 1027, with low noise} */
    public static Staquia defaults() {
        return Preset.DEFAULT.create();
    }

    /** {@return the {@link Preset#DEFAULT} system with this noise} */
    public static Staquia defaults(Noise noise) {
        return Preset.DEFAULT.create(noise);
    }

    /** {@return the {@link Preset#ALPHABET} system, base 27, with low noise} */
    public static Staquia alphabet() {
        return Preset.ALPHABET.create();
    }

    /** {@return the {@link Preset#ALPHABET} system with this noise} */
    public static Staquia alphabet(Noise noise) {
        return Preset.ALPHABET.create(noise);
    }

    /** {@return the {@link Preset#ASCII} system, base 90, with low noise} */
    public static Staquia ascii() {
        return Preset.ASCII.create();
    }

    /** {@return the {@link Preset#ASCII} system with this noise} */
    public static Staquia ascii(Noise noise) {
        return Preset.ASCII.create(noise);
    }

    /** {@return the {@link Preset#URL_SAFE} system, base 64, with low noise} */
    public static Staquia urlSafe() {
        return Preset.URL_SAFE.create();
    }

    /** {@return the {@link Preset#URL_SAFE} system with this noise} */
    public static Staquia urlSafe(Noise noise) {
        return Preset.URL_SAFE.create(noise);
    }

    /** {@return the {@link Preset#BASE36} system, base 36, with low noise} */
    public static Staquia base36() {
        return Preset.BASE36.create();
    }

    /** {@return the {@link Preset#BASE36} system with this noise} */
    public static Staquia base36(Noise noise) {
        return Preset.BASE36.create(noise);
    }

    /**
     * Seeds the noise of the current thread: the same seed gives the same random digits and positions as the other
     * languages, for tests. The seed is read as 64 unsigned bits ({@code Long.parseUnsignedLong} for one above
     * {@link Long#MAX_VALUE}). Never give every client the same seed (a constant or the clock), or they all draw the
     * same digits and collide again.
     *
     * @param seed the seed
     */
    public static void noiseSeed(long seed) {
        NoiseRandom.seed(seed);
    }

    /** Seeds the noise of the current thread with a new seed from the operating system. */
    public static void noiseSeed() {
        NoiseRandom.seed();
    }

    @Override
    public Result<Position, PositionError> start() {
        return forger.start();
    }

    @Override
    public Result<Position, PositionError> next(Position reference) {
        return forger.next(Position.required(reference));
    }

    @Override
    public Result<Position, PositionError> previous(Position reference) {
        return forger.previous(Position.required(reference));
    }

    @Override
    public Result<Position, PositionError> core(Position before, Position after) {
        return forger.core(Position.required(before), Position.required(after));
    }

    @Override
    public Result<Position, PositionError> forge(String text) {
        return forger.forge(Objects.requireNonNull(text, "text"));
    }

    @Override
    public Result<Position, PositionError> fromDigits(List<Integer> digits) {
        return forger.fromDigits(Objects.requireNonNull(digits, "digits"));
    }

    /**
     * {@return the position of its digits}, like {@link #fromDigits(List)}
     *
     * @param digits the digits, from {@code 0} to {@code base - 1}
     */
    public Result<Position, PositionError> fromDigits(int... digits) {
        return Forging.fromDigits(system, Objects.requireNonNull(digits, "digits").clone());
    }

    @Override
    public Optional<List<Position>> spread(Position left, Position right, int count) {
        var positions = Spreading.spread(system, Position.required(left), Position.required(right), count);
        return Optional.ofNullable(positions).map(List::copyOf);
    }

    @Override
    public Optional<SystemOverflowError> stackRoom(int count) {
        return Optional.ofNullable(Spreading.stackRoom(system, count));
    }

    @Override
    public boolean isDeterministic() {
        return deterministic;
    }

    /**
     * {@return the same system creating its positions without the random digits}, for example to space a list again
     * with the same positions every time. The system itself doesn't change.
     */
    @Override
    public Staquia deterministic() {
        if (deterministic) {
            return this;
        }
        var created = twin;
        if (created == null) {
            twin = created = new Staquia(system, true);
        }
        return created;
    }

    @Override // Without noise, or when it is already noisy, the same system
    public Staquia noisy() {
        return system.noise() == Noise.OFF || !deterministic ? this : new Staquia(system, false);
    }

    @Override
    public boolean hasOverflow(Position position) {
        return Verifier.hasOverflow(system, Position.required(position));
    }

    @Override
    public boolean isThresholdReached(Position position) {
        return Verifier.isThresholdReached(system, Position.required(position));
    }

    /**
     * {@return whether the random digits can't fit whole after this position}: its length is above
     * {@code ln + lu}. Always {@code false} without noise.
     *
     * @param position the position to check
     */
    public boolean isCollisionRisk(Position position) {
        return Jitter.isCollisionRisk(system, Position.required(position));
    }

    /**
     * {@return whether the position was created by a system with the same digits and {@code ln}}
     *
     * @param position the position to check
     */
    public boolean owns(Position position) {
        return Verifier.owns(system, Position.required(position));
    }

    /** {@return the configuration of the system: its characters, lengths, threshold and noise} */
    public StaquiaInfo info() {
        return StaquiaInfo.of(system);
    }

    /** {@return whether both systems have the same configuration (characters, lengths, threshold and noise)} */
    @Override
    public boolean equals(Object other) {
        return other instanceof Staquia staquia && system.equals(staquia.system);
    }

    @Override
    public int hashCode() {
        return system.hashCode();
    }

    /** {@return the configuration, for logs and debugging} */
    @Override
    public String toString() {
        return "Staquia" + info();
    }
}
