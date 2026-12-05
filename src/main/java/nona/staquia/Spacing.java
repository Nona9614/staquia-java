package nona.staquia;

import java.util.Comparator;
import java.util.stream.IntStream;

/**
 * The positions of many values at once: the order of untrusted rows, filling the missing positions, or spacing every
 * one again. Always deterministic.
 */
final class Spacing {
    private Spacing() {
    }

    /** The order of untrusted rows (indexes of the originals) and their positions, in that order. */
    record Repaired(int[] order, Position[] positions) {
    }

    /**
     * {@return the order of untrusted rows and their positions}: sorted by position (stable), the rows without one at
     * the end; equal positions keep the first one, the others get {@code null} (a new position after it).
     */
    static Repaired repaired(Position[] originals) {
        var positioned = IntStream.range(0, originals.length).filter(i -> originals[i] != null).boxed()
                .sorted(Comparator.comparing(i -> originals[i]));
        var missing = IntStream.range(0, originals.length).filter(i -> originals[i] == null).boxed();
        var order = java.util.stream.Stream.concat(positioned, missing).mapToInt(Integer::intValue).toArray();
        var positions = new Position[order.length];
        Position kept = null;
        for (var k = 0; k < order.length; k++) {
            var position = originals[order[k]];
            if (position != null) {
                if (kept != null && position.equals(kept)) {
                    position = null;
                } else {
                    kept = position;
                }
            }
            positions[k] = position;
        }
        return new Repaired(order, positions);
    }

    /**
     * Gives a position to every {@code null} between the ones that have it, without changing those. A run between two
     * positions is filled by halves, so the new positions stay as short as possible. {@return {@code false} if they
     * don't fit}
     */
    static boolean fill(Forger forger, Position[] positions) {
        var i = 0;
        while (i < positions.length) {
            if (positions[i] != null) {
                i++;
                continue;
            }
            // The run of entries without position is [i, j)
            var j = i;
            while (j < positions.length && positions[j] == null) {
                j++;
            }
            var left = i > 0 ? positions[i - 1] : null;
            var right = j < positions.length ? positions[j] : null;
            var filled = left != null && right != null
                    ? bisect(forger, positions, i, j, left, right)
                    : stack(forger, positions, i, j, left, right);
            if (!filled) {
                return false;
            }
            i = j;
        }
        return true;
    }

    /** Gives every entry a new position, stacked from {@code start}. {@return the error if they don't fit, else null} */
    static PositionError respace(Forger forger, Position[] positions) {
        var result = forger.start();
        for (var i = 0; i < positions.length; i++) {
            if (!(result instanceof Result.Ok<Position, PositionError> ok)) {
                return result.error();
            }
            positions[i] = ok.value();
            if (i + 1 < positions.length) {
                result = forger.next(ok.value());
            }
        }
        return null;
    }

    private static boolean bisect(Forger forger, Position[] positions, int start, int end, Position left,
            Position right) {
        if (start >= end) {
            return true;
        }
        var middle = (start + end) >> 1;
        if (!(forger.core(left, right) instanceof Result.Ok<Position, PositionError> core)) {
            return false;
        }
        positions[middle] = core.value();
        return bisect(forger, positions, start, middle, left, core.value())
                && bisect(forger, positions, middle + 1, end, core.value(), right);
    }

    /**
     * Fills {@code [start, end)} with stacked positions: before {@code right}, or after {@code left} (from
     * {@code start} without either).
     */
    private static boolean stack(Forger forger, Position[] positions, int start, int end, Position left,
            Position right) {
        if (right != null) {
            var reference = right;
            for (var k = end - 1; k >= start; k--) {
                if (!(forger.previous(reference) instanceof Result.Ok<Position, PositionError> previous)) {
                    return false;
                }
                positions[k] = reference = previous.value();
            }
            return true;
        }
        var result = left != null ? forger.next(left) : forger.start();
        for (var k = start; k < end; k++) {
            if (!(result instanceof Result.Ok<Position, PositionError> ok)) {
                return false;
            }
            positions[k] = ok.value();
            if (k + 1 < end) {
                result = forger.next(ok.value());
            }
        }
        return true;
    }
}
