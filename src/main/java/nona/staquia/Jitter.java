package nona.staquia;

/**
 * The random digits at the end of the new positions of a system with noise, used by its noisy forger. The random
 * digits only ever go into {@code Z}, after the digits of the deterministic position.
 */
final class Jitter {
    private Jitter() {
    }

    /**
     * {@return {@code Z} followed by the random digits that fit in {@code lz}} (up to {@code lr}). The last random digit
     * is never the zero, so a position never ends with it.
     */
    static Digits pollute(ComplexSystem system, Digits z) {
        var count = Math.min(system.lr(), Math.max(system.lz() - NumberShape.length(z), 0));
        var polluted = z.copy();
        NumberShape.extend(polluted, count);
        // From the most significant random digit to the last one
        for (var n = count - 1; n >= 0; n--) {
            var last = n == 0;
            var choices = last ? system.base() - 1 : system.base();
            // random * choices could round up to choices when random is very close to 1
            var digit = Math.min((int) (NoiseRandom.next() * choices), choices - 1);
            polluted.set(n, last ? digit + 1 : digit);
        }
        return polluted;
    }

    /**
     * {@return the position with this {@code N} and this deterministic {@code Z}, polluted}. When the random digits
     * don't fit whole the position is returned inside a {@link CollisionRiskError}.
     */
    static Result<Position, PositionError> assemble(ComplexSystem system, Digits n, Digits z) {
        var polluted = pollute(system, z);
        var count = NumberShape.length(polluted) - NumberShape.length(z);
        var ln = system.ln();
        var digits = new int[ln + NumberShape.length(polluted)];
        var k = 0;
        for (var i = ln - 1; i >= 0; i--) {
            digits[k++] = n.get(i);
        }
        for (var i = polluted.upper(); i >= polluted.lower(); i--) {
            digits[k++] = polluted.get(i);
        }
        var result = Forging.result(system, digits.length, digits);
        return count == system.lr() ? result : asCollisionRisk(result, count);
    }

    /**
     * {@return a stacked position ({@code start}, {@code next}, {@code previous}) with its {@code Z} replaced by the
     * random digits}. Its {@code N} doesn't change, and the zero that ends a stacked position becomes the noise.
     */
    static Result<Position, PositionError> stacked(ComplexSystem system, Result<Position, PositionError> exact) {
        var position = usable(exact);
        return position != null ? assemble(system, Composer.nOf(position), new FixedDigits(0, -1)) : exact;
    }

    /**
     * {@return a position between two others that ends with the random digits} (the noisy {@code core});
     * {@code null} when not even one random digit fits.
     *
     * <p>The deterministic part {@code U} is the shortest integer of {@code width} digits (from {@code ln}) whose
     * suffixes are all between both positions: from the ceiling of {@code before} to the floor of {@code after}
     * (excluded). {@code U} is the middle of that range, so it is never the start of {@code after}, and any random
     * digits after it keep the order of the strings.</p>
     */
    static Result<Position, PositionError> between(ComplexSystem system, Position before, Position after) {
        var mismatch = Forging.verify(system, before);
        if (mismatch == null) {
            mismatch = Forging.verify(system, after);
        }
        if (mismatch != null) {
            return Result.err(mismatch);
        }
        var swap = before.compareTo(after) > 0;
        var low = swap ? after : before;
        var high = swap ? before : after;
        var ln = system.ln();
        // At least one random digit must fit: width < lmax
        for (var width = ln; width < system.lmax(); width++) {
            var first = Composer.ceil(system.base(), low, width);
            var end = Composer.floor(high, width);
            if (NumberCompare.compare(end, first) <= 0) {
                continue;
            }
            var middle = system.between(first, end, true);
            // Rounded down when the middle is not exact: still before the end
            if (middle.lower() < 0) {
                middle.set(-1, 0);
                middle.lower(0);
            }
            if (middle.upper() < width - 1) {
                NumberShape.expand(middle, width - 1 - middle.upper());
            }
            // N is the first ln digits, the deterministic Z the rest
            var n = middle.copy();
            NumberShape.shrink(n, width - ln);
            Digits z;
            if (width > ln) {
                z = middle.copy();
                for (var i = 0; i < ln; i++) {
                    NumberShape.pop(z);
                }
            } else {
                z = new FixedDigits(0, -1);
            }
            return assemble(system, n, z);
        }
        return null;
    }

    /**
     * {@return whether the random digits can't fit whole after this position}: its measured length is above
     * {@code ln + lu}. Always {@code false} without noise ({@code lu = lz}).
     */
    static boolean isCollisionRisk(NumberSystem system, Position position) {
        return position.measured() > system.ln() + system.lu();
    }

    /** {@return the valid position of a result: its value, or the position of a threshold warning; else null} */
    static Position usable(Result<Position, PositionError> result) {
        if (result instanceof Result.Ok<Position, PositionError> ok) {
            return ok.value();
        }
        return result.error() instanceof ThresholdReachedError threshold ? threshold.position() : null;
    }

    /** {@return the valid position of a result as a collision risk with {@code random} random digits} */
    static Result<Position, PositionError> asCollisionRisk(Result<Position, PositionError> result, int random) {
        var position = usable(result);
        return position != null ? Result.err(new CollisionRiskError(position, random)) : result;
    }
}
