package nona.staquia;

/** The conversions between positions and the numbers of the algorithms. */
final class Composer {
    private Composer() {
    }

    /** {@return every digit of a position as a number} */
    static Digits raw(Position position) {
        return FixedDigits.of(position.raw());
    }

    /** {@return the {@code N} section of a position as a number} */
    static Digits nOf(Position position) {
        return FixedDigits.of(java.util.Arrays.copyOf(position.raw(), position.nLength()));
    }

    /**
     * {@return a position as an integer of {@code width} digits, rounded down}: completed with zeroes when it is
     * shorter, and without the digits after {@code width} when it is longer.
     */
    static Digits floor(Position position, int width) {
        var length = position.length();
        var number = raw(position);
        if (width >= length) {
            NumberShape.extend(number, width - length);
        } else {
            NumberShape.shrink(number, length - width);
        }
        return number;
    }

    /**
     * {@return a position as an integer of {@code width} digits, rounded up}: its {@link #floor}, plus one when a digit
     * after {@code width} is not a zero.
     */
    static Digits ceil(int base, Position position, int width) {
        var number = floor(position, width);
        var length = position.length();
        if (width >= length) {
            return number;
        }
        // The floor scaled back to the whole position: equal when every dropped digit is a zero
        var scaled = number.copy();
        NumberShape.extend(scaled, length - width);
        return NumberCompare.compare(scaled, raw(position)) == 0 ? number : Sums.after(base, number, false);
    }
}
