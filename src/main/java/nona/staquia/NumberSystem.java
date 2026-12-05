package nona.staquia;

/**
 * The configuration of a system and the lengths derived from it (JavaScript's {@code INumberSystem}). The aggregates
 * read the system through this interface, never through {@link ConfiguredSystem}.
 */
interface NumberSystem {

    /** {@return the meaning of the digits: the characters and {@code ln}} */
    Signature signature();

    /** {@return the number of digits, the zero included} */
    int base();

    /** {@return the length of {@code N}} */
    int ln();

    /** {@return the maximum length of {@code Z}} */
    int lz();

    /** {@return the maximum length of a position, {@code ln + lz}} */
    int lmax();

    /** {@return the threshold factor, from 0 to 1} */
    double factor();

    /** {@return the length that reaches the threshold, {@code ceil((1 - factor) * lmax)}} */
    int lthreshold();

    /** {@return the random digits at the end of every new position} */
    Noise noise();

    /** {@return the number of random digits, from {@link #noise()}} */
    int lr();

    /** {@return the digits of {@code Z} left for the order, {@code lz - lr}} */
    int lu();
}
