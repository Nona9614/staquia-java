package nona.staquia;

import java.util.ArrayList;

/**
 * The middle of two numbers: between two integers, or between two fractions as short as possible. The same algorithms
 * as JavaScript, Rust, Python and C#: the positions must be identical in every language.
 */
final class Halves {
    private Halves() {
    }

    /** How {@link #compactNumbers} aligns two numbers of different lengths. */
    enum Mode {
        /** Adds zeroes at the left of the shorter number (integers). */
        BETWEEN,

        /** Adds zeroes at the right of the shorter number (fractions). */
        DIVERGE,
    }

    /** Both numbers without their common digits and the common digits, the most significant first. */
    record Compacted(Digits smaller, Digits bigger, Digits repeated) {
    }

    /** The middle of two integers. */
    static Digits between(int base, Digits before, Digits after, boolean roundUp) {
        var compacted = compactNumbers(before.copy(), after.copy(), Mode.BETWEEN);
        var value = half(base, compacted.smaller(), compacted.bigger(), roundUp);
        NumberShape.stack(value, compacted.repeated());
        return value;
    }

    /** The middle of two fractions, as short as possible. */
    static Digits diverge(int base, Digits first, Digits second) {
        var compacted = compactNumbers(first.copy(), second.copy(), Mode.DIVERGE);
        var value = clean(half(base, compacted.smaller(), compacted.bigger(), true), compacted.smaller(),
                compacted.bigger());
        NumberShape.stack(value, compacted.repeated());
        return value;
    }

    /**
     * The middle of two aligned numbers. It has one fractional digit (index {@code -1}) when the half is not exact,
     * unless {@code roundUp} allows rounding it up and there is room for it.
     */
    static Digits half(int base, Digits before, Digits after, boolean roundUp) {
        var value = new FixedDigits(-1, before.upper());
        // JavaScript works with halves (x.5), these are doubled to stay integers
        var trailing2 = 0;
        for (var i = value.upper(); i >= value.lower(); i--) {
            var q2 = after.get(i) + before.get(i) + trailing2;
            var m2 = q2 % 2;
            value.set(i, (q2 - m2) / 2);
            trailing2 = m2 * base;
        }
        var hasDecimals = value.get(-1) != 0;
        var difference = Sums.substract(base, after, before);
        var roundable = !difference.negative()
                && !(difference.value().upper() == 0 && difference.value().get(0) < 3);
        if (!hasDecimals) {
            value.set(-1, 0);
            value.lower(0);
        } else if (roundUp && roundable) {
            value.set(-1, 0);
            value.lower(0);
            NumberShape.add(value, 0, 1);
        }
        Sums.resolveOverflow(base, value);
        return value;
    }

    /**
     * Aligns both numbers, orders them and moves their common most significant digits apart. The numbers are changed
     * in place: pass copies to keep the originals.
     */
    static Compacted compactNumbers(Digits first, Digits second, Mode mode) {
        var diff = first.upper() - second.upper();
        var shorter = diff < 0 ? first : second;
        var size = Math.abs(diff);
        if (size != 0) {
            if (mode == Mode.BETWEEN) {
                NumberShape.expand(shorter, size);
            } else {
                NumberShape.extend(shorter, size);
            }
        }
        var swap = NumberCompare.compare(first, second) > 0;
        var smaller = swap ? second : first;
        var bigger = swap ? first : second;
        // The common digits, from the most significant
        var codes = new ArrayList<Integer>();
        var index = smaller.upper();
        while (index > -1 && smaller.get(index) == bigger.get(index)) {
            codes.add(smaller.get(index));
            NumberShape.pop(smaller);
            NumberShape.pop(bigger);
            index--;
        }
        var repeated = new FixedDigits(0, codes.size() - 1);
        for (var i = 0; i < codes.size(); i++) {
            repeated.set(repeated.upper() - i, codes.get(i));
        }
        return new Compacted(smaller, bigger, repeated);
    }

    /**
     * Removes the least significant digits of {@code value} that are not needed to keep it between {@code before} and
     * {@code after}.
     */
    static Digits clean(Digits value, Digits before, Digits after) {
        var n = value.upper();
        var unset = value.lower() - 1;
        var beforeIndex = unset;
        var afterIndex = unset;
        // The first digit, from the most significant, where value leaves one of its neighbors
        while (n >= value.lower()) {
            if (before.get(n) < value.get(n)) {
                beforeIndex = n;
            }
            if (value.get(n) < after.get(n)) {
                afterIndex = n;
            }
            if (beforeIndex != unset || afterIndex != unset) {
                break;
            }
            n--;
        }
        if (beforeIndex == unset && afterIndex == unset) {
            return value;
        }
        // Then the first digit where it leaves the other one
        if (afterIndex == unset) {
            while (n >= value.lower() && value.get(n) >= after.get(n)) {
                n--;
            }
        } else {
            while (n >= value.lower() && before.get(n) >= value.get(n)) {
                n--;
            }
        }
        if (n < value.lower()) {
            return value;
        }
        var number = new FixedDigits(value.lower(), value.upper() - n + value.lower());
        for (var i = value.upper(); i >= n; i--) {
            number.set(i - n + value.lower(), value.get(i));
        }
        return number;
    }
}
