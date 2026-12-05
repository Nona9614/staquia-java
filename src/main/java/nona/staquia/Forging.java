package nona.staquia;

import java.util.Arrays;

/**
 * The functions that create positions: the ones of the deterministic forger, also used by the noisy one before it adds
 * the random digits.
 */
final class Forging {
    private Forging() {
    }

    /**
     * {@return the position with these digits and measured length}: an overflow above {@code lmax}, a threshold warning
     * from {@code lthreshold}.
     */
    static Result<Position, PositionError> result(ComplexSystem system, int length, int[] digits) {
        if (length > system.lmax()) {
            var cut = new Position(system.signature(), Arrays.copyOf(digits, Math.min(digits.length, system.lmax() + 1)),
                    length);
            return Result.err(new SystemOverflowError(cut, length, system.lmax(), null));
        }
        var position = new Position(system.signature(), digits, length);
        return length >= system.lthreshold()
                ? Result.err(new ThresholdReachedError(position, length, system.lthreshold()))
                : Result.ok(position);
    }

    /** {@return the error of a position of another system (its digits mean something else), or {@code null}} */
    static SystemMismatchError verify(ComplexSystem system, Position position) {
        return Verifier.owns(system, position) ? null : new SystemMismatchError(position);
    }

    /** {@return the position of a number of the algorithms} (JavaScript {@code from}) */
    static Result<Position, PositionError> compose(ComplexSystem system, Digits number) {
        var length = NumberShape.length(number);
        var ln = system.ln();
        var n = new FixedDigits(0, ln - 1);
        var z = new FixedDigits();
        if (length > ln) {
            var offset = number.upper() - n.upper();
            for (var i = ln - 1; i >= 0; i--) {
                n.set(i, number.get(i + offset));
            }
            var remaining = offset - number.lower();
            z.upper(remaining - 1);
            for (var k = 0; k < remaining; k++) {
                z.set(remaining - 1 - k, number.get(offset - 1 - k));
            }
        } else if (length == ln) {
            for (var i = number.upper(); i >= number.lower(); i--) {
                n.set(i, number.get(i));
            }
        } else {
            var offset = ln - length;
            for (var i = ln - 1; i >= offset; i--) {
                n.set(i, number.get(i - offset));
            }
        }
        var digits = new int[ln + z.upper() + 1];
        var k = 0;
        for (var i = ln - 1; i >= 0; i--) {
            digits[k++] = n.get(i);
        }
        for (var i = z.upper(); i >= 0; i--) {
            digits[k++] = z.get(i);
        }
        return result(system, length, digits);
    }

    /** {@return the position of its digits, {@code N} followed by {@code Z}, the most significant first} */
    static Result<Position, PositionError> fromDigits(ComplexSystem system, int[] values) {
        var signature = system.signature();
        for (var index = 0; index < values.length; index++) {
            if (values[index] < 0 || values[index] >= system.base()) {
                var text = new StringBuilder();
                for (var digit : values) {
                    text.append(digit >= 0 && digit < system.base() ? Lexicon.character(signature, digit) : '�');
                }
                return Result.err(new InvalidCharacterError(text.toString(), index, Lexicon.describe(signature)));
            }
        }
        if (values.length > system.lmax()) {
            var cut = new Position(signature, Arrays.copyOf(values, system.lmax() + 1), values.length);
            return Result.err(new SystemOverflowError(cut, values.length, system.lmax(), null));
        }
        return compose(system, FixedDigits.of(values));
    }

    /** {@return the position of a string}, checking that every character is a digit of the system. */
    static Result<Position, PositionError> forge(ComplexSystem system, String text) {
        var signature = system.signature();
        var codes = new int[Math.max(text.length(), signature.ln() + 1)];
        for (var index = 0; index < text.length(); index++) {
            var code = Lexicon.code(signature, text.charAt(index));
            if (code == Lexicon.NOT_A_DIGIT) {
                return Result.err(new InvalidCharacterError(text, index, Lexicon.describe(signature)));
            }
            codes[index] = code;
        }
        // A short string (codes has room for ln + 1 digits): N is completed with zeroes to the right, Z is a single zero
        return result(system, text.length(), codes);
    }

    /** {@return the first position of a list: the middle digit repeated in the whole {@code N}} */
    static Result<Position, PositionError> start(ComplexSystem system) {
        var signature = system.signature();
        var middle = Math.max(Lexicon.code(signature, Lexicon.middle(signature)), 0);
        var digits = new int[signature.ln() + 1];
        Arrays.fill(digits, 0, signature.ln(), middle);
        return result(system, signature.ln(), digits);
    }

    /** {@return the position right after another: {@code N + 1}} */
    static Result<Position, PositionError> next(ComplexSystem system, Position reference) {
        var mismatch = verify(system, reference);
        if (mismatch != null) {
            return Result.err(mismatch);
        }
        // N has a fixed size, so its leading zeroes must be kept (no trim)
        var after = system.after(Composer.nOf(reference), false);
        // A carry beyond the fixed N size means N was already the last value
        return after.upper() >= system.ln()
                ? Result.err(new SystemOverflowError(reference, reference.length(), system.lmax(), Direction.NEXT))
                : compose(system, after);
    }

    /** {@return the position right before another: {@code N - 1}} */
    static Result<Position, PositionError> previous(ComplexSystem system, Position reference) {
        var mismatch = verify(system, reference);
        if (mismatch != null) {
            return Result.err(mismatch);
        }
        var digits = reference.raw();
        var zero = true;
        for (var i = 0; i < reference.nLength() && zero; i++) {
            zero = digits[i] == 0;
        }
        return zero
                ? Result.err(new SystemOverflowError(reference, reference.length(), system.lmax(), Direction.PREVIOUS))
                : compose(system, system.before(Composer.nOf(reference), false));
    }

    /** {@return a position between two others, in either order}: the room of {@code N} first, then {@code Z}. */
    static Result<Position, PositionError> core(ComplexSystem system, Position before, Position after) {
        var mismatch = verify(system, before);
        if (mismatch == null) {
            mismatch = verify(system, after);
        }
        if (mismatch != null) {
            return Result.err(mismatch);
        }
        if (before.compareTo(after) > 0) {
            var swap = before;
            before = after;
            after = swap;
        }
        // Not enough room in N (a difference below 2): use the Z section
        var difference = system.substract(Composer.nOf(before), Composer.nOf(after)).value();
        var number = difference.upper() == 0 && difference.get(0) < 2
                ? system.diverge(Composer.raw(before), Composer.raw(after))
                : system.between(Composer.nOf(before), Composer.nOf(after), true);
        return compose(system, number);
    }
}
