package nona.staquia;

import java.util.ArrayList;
import java.util.StringJoiner;

/**
 * A number stored in a fixed array where a digit that was never set is {@code 0}, like the Rust crate and the C#
 * library, so a copy is one array copy. The methods that change its shape (in {@link NumberShape}) keep the exact
 * semantics of the other languages, because the positions must be identical in every one.
 */
final class FixedDigits implements Digits {
    /**
     * The number of slots, enough for every index the algorithms reach with positions of up to
     * {@link Staquia#LENGTH_LIMIT} digits (from about {@code -LENGTH_LIMIT - 1} to {@code 2 * LENGTH_LIMIT + 2}).
     */
    static final int CAPACITY = 128;

    /** The slot of the index {@code 0}. */
    static final int OFFSET = 48;

    private final int[] map = new int[CAPACITY];
    private int lower;
    private int upper;

    FixedDigits() {
    }

    /** A number with these bounds. */
    FixedDigits(int lower, int upper) {
        this.lower = lower;
        this.upper = upper;
    }

    /** The number with these digits, the most significant first, at the indexes {@code length - 1} to {@code 0}. */
    static FixedDigits of(int[] digits) {
        var number = new FixedDigits(0, digits.length - 1);
        for (var i = 0; i < digits.length; i++) {
            number.set(digits.length - 1 - i, digits[i]);
        }
        return number;
    }

    @Override
    public int lower() {
        return lower;
    }

    @Override
    public void lower(int lower) {
        this.lower = lower;
    }

    @Override
    public int upper() {
        return upper;
    }

    @Override
    public void upper(int upper) {
        this.upper = upper;
    }

    @Override
    public int get(int index) {
        var slot = index + OFFSET;
        return slot >= 0 && slot < CAPACITY ? map[slot] : 0;
    }

    @Override
    public void set(int index, int digit) {
        var slot = index + OFFSET;
        if (slot >= 0 && slot < CAPACITY) {
            map[slot] = digit;
        } else if (digit != 0) {
            // The capacity covers every index the algorithms reach with valid systems
            throw new IllegalStateException("The digit index " + index + " is out of the capacity.");
        }
    }

    @Override
    public Digits copy() {
        var number = new FixedDigits(lower, upper);
        for (var i = lower; i <= upper; i++) {
            number.set(i, get(i));
        }
        return number;
    }

    /** {@return the digits from the most to the least significant, for tests and debugging} */
    @Override
    public String toString() {
        var digits = new ArrayList<Integer>();
        for (var i = upper; i >= lower; i--) {
            digits.add(get(i));
        }
        var joiner = new StringJoiner(", ", "Digits([", "], lower=" + lower + ")");
        digits.forEach(digit -> joiner.add(String.valueOf(digit)));
        return joiner.toString();
    }
}
