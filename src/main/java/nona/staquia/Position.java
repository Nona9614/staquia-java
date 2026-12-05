package nona.staquia;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * A position: {@code N} (a fixed number of digits) followed by {@code Z} (one digit or more), the string an item stores
 * and sorts by.
 *
 * <p>{@link #toString()} is the value to store, and positions sort exactly as their strings. A position is an
 * immutable value: it keeps no reference to the system or the list that created it, only the meaning of its digits, so
 * it can be compared, hashed and shared between threads freely.</p>
 * <p>Two positions are equal when they have the same value: the zeroes at the end of {@code Z} don't change it
 * ({@code "mmmmm!"} and {@code "mmmmm!!"} are equal), so {@link #equals} and {@link #compareTo} agree.</p>
 */
public final class Position implements Comparable<Position> {
    private final Signature signature;
    private final int[] digits;
    private final int measured;
    private String text;

    /**
     * A position with these digits; {@code measured} is the length the limits are compared with, {@code -1} for the
     * number of digits.
     */
    Position(Signature signature, int[] digits, int measured) {
        this.signature = signature;
        this.digits = digits;
        this.measured = measured < 0 ? digits.length : measured;
    }

    /** {@return the meaning of the digits: the characters of the system and the length of {@code N}} */
    Signature signature() {
        return signature;
    }

    /**
     * {@return the length the threshold and the maximum length of the system are compared with}, measured when the
     * position was created: it doesn't count the zeroes that complete a stacked position or a short string ({@code 5}
     * for {@code "mmmmm!"}, {@code 2} for a forged {@code "ab"}).
     */
    int measured() {
        return measured;
    }

    /** {@return the digits as an array, for the aggregates: never change it} */
    int[] raw() {
        return digits;
    }

    /** {@return the number of digits of {@code N} this position has} */
    int nLength() {
        return Math.min(signature.ln(), digits.length);
    }

    /**
     * {@return every digit, {@code N} followed by {@code Z}, the most significant first}: the zero character is
     * {@code 0}, the first character {@code 1} and the last one {@code base - 1}.
     */
    public List<Integer> digits() {
        return List.of(Arrays.stream(digits).boxed().toArray(Integer[]::new));
    }

    /** {@return the digits of the {@code N} section, the most significant first} */
    public List<Integer> n() {
        return digits().subList(0, nLength());
    }

    /**
     * {@return the digits of the {@code Z} section, the most significant first}: the part that grows when an item is
     * moved between two others. A stacked position has a single zero digit there.
     */
    public List<Integer> z() {
        return digits().subList(nLength(), digits.length);
    }

    /** {@return the length of the position string, in characters ({@code N} plus {@code Z})} */
    public int length() {
        return digits.length;
    }

    /** {@return the string to store} */
    @Override
    public String toString() {
        var cached = text;
        if (cached == null) {
            var characters = new char[digits.length];
            for (var i = 0; i < digits.length; i++) {
                characters[i] = Lexicon.character(signature, digits[i]);
            }
            text = cached = new String(characters);
        }
        return cached;
    }

    /** {@return whether this position sorts before the other one} */
    public boolean isBefore(Position other) {
        return compareTo(other) < 0;
    }

    /** {@return whether this position sorts after the other one} */
    public boolean isAfter(Position other) {
        return compareTo(other) > 0;
    }

    /** Compares the positions by value, exactly as their strings sort. */
    @Override
    public int compareTo(Position other) {
        return Ordinal.compare(this, other);
    }

    /** {@return whether both positions have the same value} */
    @Override
    public boolean equals(Object other) {
        return other instanceof Position position && Ordinal.compare(this, position) == 0;
    }

    @Override
    public int hashCode() {
        return Ordinal.hash(this);
    }

    /** {@return the position, checked not to be {@code null}: the argument check of every method that takes one} */
    static Position required(Position position) {
        return Objects.requireNonNull(position, "position");
    }
}
