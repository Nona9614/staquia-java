package nona.staquia;

/**
 * The arithmetic of a system in its own base (JavaScript's {@code IAlgorithms}). {@link ConfiguredSystem} implements
 * it with the functions of {@link Sums} and {@link Halves}, which take the base explicitly.
 */
interface Arithmetic {

    /** {@return the number plus one unit}; {@code trim} drops the leading zeroes. */
    Digits after(Digits value, boolean trim);

    /** {@return the number minus one unit}; {@code trim} drops the leading zeroes. */
    Digits before(Digits value, boolean trim);

    /** {@return a number between two others} */
    Digits between(Digits before, Digits after, boolean roundUp);

    /** {@return the shortest number between two that only differ in their last digits} */
    Digits diverge(Digits first, Digits second);

    /** {@return {@code left} minus {@code right}, and whether it is negative} */
    Sums.Difference substract(Digits left, Digits right);

    /** {@return the sum of two numbers} */
    Digits sum(Digits left, Digits right);

    /** {@return the number divided by an integer} */
    Digits divide(Digits number, int divisor);
}
