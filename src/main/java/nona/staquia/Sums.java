package nona.staquia;

import static nona.staquia.NumberShape.add;

/**
 * The carrying arithmetic of the positions: one unit more or less, sums, differences and divisions. The same algorithms
 * as JavaScript, Rust, Python and C#: the positions must be identical in every language.
 */
final class Sums {
    private Sums() {
    }

    /** {@code left - right}, as its magnitude and whether it is negative. */
    record Difference(Digits value, boolean negative) {
    }

    /**
     * {@code left + right} of two integers. The result keeps the length of the longest one (its leading zeroes too),
     * and grows one digit only when the sum carries beyond it.
     */
    static Digits sum(int base, Digits left, Digits right) {
        var total = new FixedDigits();
        var upper = Math.max(left.upper(), right.upper());
        var carry = 0;
        for (var n = 0; n <= upper; n++) {
            var digit = left.get(n) + right.get(n) + carry;
            carry = digit >= base ? 1 : 0;
            total.set(n, digit - carry * base);
        }
        total.upper(upper);
        if (carry != 0) {
            total.upper(total.upper() + 1);
            total.set(total.upper(), carry);
        }
        return total;
    }

    /** {@code value + 1}; {@code trim} removes the leading zeroes first. */
    static Digits after(int base, Digits value, boolean trim) {
        var number = value.copy();
        add(number, 0, 1);
        if (trim) {
            NumberShape.compact(number);
        }
        NumberShape.expand(number, 1);
        resolveOverflow(base, number);
        if (number.get(number.upper()) == 0) {
            NumberShape.pop(number);
        }
        return number;
    }

    /** {@code value - 1}; {@code trim} removes the leading zeroes first. */
    static Digits before(int base, Digits value, boolean trim) {
        var number = value.copy();
        add(number, 0, -1);
        if (trim) {
            NumberShape.compact(number);
        }
        NumberShape.expand(number, 1);
        var n = number.lower();
        while (n <= number.upper() && number.get(n) < 0) {
            add(number, n, base);
            add(number, n + 1, -1);
            n++;
        }
        if (number.get(number.upper()) <= 0) {
            NumberShape.pop(number);
        }
        return number;
    }

    /** {@code left - right}, as its magnitude and whether it is negative. */
    static Difference substract(int base, Digits left, Digits right) {
        var result = new FixedDigits();
        left = left.copy();
        var x = right.lower();
        while (x <= right.upper()) {
            var value = left.get(x) - right.get(x);
            if (value < 0) {
                add(left, x + 1, -1);
                value += base;
            }
            result.set(x, value);
            x++;
        }
        result.upper(x - 1);
        var negative = left.get(x) == -1;
        if (negative) {
            result.upper(x);
            // The complement: base ^ x - result
            var restore = new FixedDigits();
            restore.set(x, 1);
            for (var i = 0; i <= x; i++) {
                var value = restore.get(i) - result.get(i);
                if (value < 0) {
                    add(restore, i + 1, -1);
                    value += base;
                }
                result.set(i, value);
            }
        }
        NumberShape.compact(result);
        return new Difference(result, negative);
    }

    /** {@code number / divisor} of an integer by a positive integer, rounded down and without leading zeroes. */
    static Digits divide(int base, Digits number, int divisor) {
        var quotient = new FixedDigits(0, number.upper());
        var remainder = 0L;
        for (var n = number.upper(); n >= 0; n--) {
            var dividend = remainder * base + number.get(n);
            quotient.set(n, (int) (dividend / divisor));
            remainder = dividend % divisor;
        }
        NumberShape.compact(quotient);
        return quotient;
    }

    /** Moves to the next index every digit equal to or bigger than the base. */
    static void resolveOverflow(int base, Digits number) {
        for (var n = number.lower(); n <= number.upper(); n++) {
            if (number.get(n) >= base) {
                add(number, n, -base);
                add(number, n + 1, 1);
            }
        }
    }
}
