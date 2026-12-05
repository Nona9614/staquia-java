package nona.staquia;

import java.util.ArrayList;
import java.util.List;

/**
 * Spacing many positions at once: the room check of {@code sort} and {@code rebalance}, and the spread of
 * {@code repair}.
 */
final class Spreading {
    private Spreading() {
    }

    /**
     * Whether {@code count} positions can be stacked from {@code start} with {@code next}, without creating them: the
     * last one is {@code start + (count - 1)} in {@code N}, one addition of {@code ln} digits.
     * {@return {@code null} when they fit, or the error the last {@code next} would return}
     */
    static SystemOverflowError stackRoom(ComplexSystem system, int count) {
        var signature = system.signature();
        var base = (long) system.base();
        var middle = Math.max(Lexicon.code(signature, Lexicon.middle(signature)), 0);
        var remaining = (long) Math.max(count - 1, 0);
        var carry = 0L;
        for (var i = 0; i < signature.ln(); i++) {
            carry = (middle + remaining % base + carry) / base;
            remaining /= base;
        }
        if (carry == 0 && remaining == 0) {
            return null;
        }
        // Next stops at the last value of N: every digit is the last one
        var digits = new int[signature.ln() + 1];
        java.util.Arrays.fill(digits, 0, signature.ln(), system.base() - 1);
        var edge = new Position(signature, digits, signature.ln());
        return new SystemOverflowError(edge, edge.length(), system.lmax(), Direction.NEXT);
    }

    /**
     * {@return {@code count} positions spread evenly between {@code left} and {@code right}, as short as possible};
     * {@code null} if they don't fit in {@code ln + 2} digits (nor before the threshold).
     *
     * <p>Each length {@code width} is tried from {@code ln + 1}: {@code left} is read rounded down and {@code right}
     * rounded up, and the gap between them is divided in {@code count + 1} equal steps. The zeroes at the end of
     * {@code Z} are removed, keeping one digit, like the other languages.</p>
     */
    static List<Position> spread(ComplexSystem system, Position left, Position right, int count) {
        var ln = system.ln();
        var limit = Math.min(Math.min(ln + 2, Math.max(system.lthreshold() - 1, 0)), system.lmax());
        for (var width = ln + 1; width <= limit; width++) {
            var low = Composer.floor(left, width);
            var high = Composer.ceil(system.base(), right, width);
            var gap = system.substract(high, low).value();
            var step = system.divide(gap, count + 1);
            if (NumberShape.isZero(step)) {
                continue;
            }
            var current = low;
            var positions = new ArrayList<Position>(count);
            for (var i = 0; i < count; i++) {
                current = system.sum(current, step);
                var number = current.copy();
                // The zeroes at the end of Z, keeping one digit
                while (number.upper() > ln && number.get(0) == 0) {
                    NumberShape.shrink(number, 1);
                }
                if (!(Forging.compose(system, number) instanceof Result.Ok<Position, PositionError> ok)) {
                    return null;
                }
                positions.add(ok.value());
            }
            return positions;
        }
        return null;
    }
}
