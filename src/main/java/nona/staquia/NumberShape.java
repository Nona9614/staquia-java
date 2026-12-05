package nona.staquia;

/** The functions that change the length of a number. */
final class NumberShape {
    private NumberShape() {
    }

    /** Removes the most significant digit. */
    static void pop(Digits number) {
        number.set(number.upper(), 0);
        number.upper(number.upper() - 1);
    }

    /** Removes the zeroes at the left; a number of only zeroes becomes the single digit {@code 0}. */
    static void compact(Digits number) {
        var upper = number.upper();
        var n = number.upper();
        while (n >= number.lower() && number.get(n) == 0) {
            number.set(n, 0);
            upper--;
            n--;
        }
        if (upper < 0) {
            number.lower(0);
            upper = 0;
            number.set(0, 0);
        }
        number.upper(upper);
    }

    /** Adds {@code size} zeroes at the left. */
    static void expand(Digits number, int size) {
        var upper = number.upper();
        number.upper(upper + size);
        for (var i = upper + 1; i <= upper + size; i++) {
            number.set(i, 0);
        }
    }

    /**
     * Shifts the digits from the index {@code 0} by {@code size} and fills the gap with zeroes. It always shifts from
     * the index {@code 0} (not from {@code lower}), like the other languages, so the positions stay identical.
     */
    static void extend(Digits number, int size) {
        var upper = number.upper();
        number.upper(upper + size);
        for (var n = upper; n >= 0; n--) {
            number.set(n + size, number.get(n));
        }
        for (var n = 0; n < size; n++) {
            number.set(n, 0);
        }
    }

    /** Writes the digits of {@code other} at the left of this number. */
    static void stack(Digits number, Digits other) {
        var upper = number.upper();
        for (var i = other.lower(); i <= other.upper(); i++) {
            upper++;
            number.set(upper, other.get(i));
        }
        number.upper(upper);
    }

    /**
     * Removes the {@code size} least significant digits, the opposite of {@link #extend}: the number divided by
     * {@code base ^ size}, rounded down. Shrinking every digit leaves the single digit {@code 0}.
     */
    static void shrink(Digits number, int size) {
        if (size <= 0) {
            return;
        }
        var upper = number.upper();
        for (var n = number.lower(); n <= upper - size; n++) {
            number.set(n, number.get(n + size));
        }
        for (var n = Math.max(upper - size + 1, number.lower()); n <= upper; n++) {
            number.set(n, 0);
        }
        number.upper(Math.max(upper - size, number.lower()));
    }

    /** {@return the number of digits between both bounds, {@code 0} for an empty number} */
    static int length(Digits number) {
        return Math.max(number.upper() - number.lower() + 1, 0);
    }

    /** {@return whether the number is the single digit zero} */
    static boolean isZero(Digits number) {
        return number.upper() == 0 && number.lower() == 0 && number.get(0) == 0;
    }

    /** Adds {@code amount} to the digit at an index (the {@code number[i] += amount} of the other languages). */
    static void add(Digits number, int index, int amount) {
        number.set(index, number.get(index) + amount);
    }
}
