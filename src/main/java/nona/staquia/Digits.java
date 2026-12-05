package nona.staquia;

/**
 * A number of any base, stored by the index of each digit: the index {@code 0} is the least significant digit and
 * negative indexes are fractional digits. The algorithms, the composer and the noise work on this interface (like
 * JavaScript's {@code IDigits}); {@link FixedDigits} implements it, and the shape operations are in
 * {@link NumberShape}.
 */
interface Digits {

    /** {@return the index of the least significant digit} */
    int lower();

    /** Sets the index of the least significant digit. */
    void lower(int lower);

    /** {@return the index of the most significant digit} */
    int upper();

    /** Sets the index of the most significant digit. */
    void upper(int upper);

    /** {@return the digit at an index; a digit never set reads as {@code 0}} */
    int get(int index);

    /** Sets the digit at an index. */
    void set(int index, int digit);

    /** {@return a copy with only the digits inside the bounds (JavaScript {@code clone})} */
    Digits copy();
}
