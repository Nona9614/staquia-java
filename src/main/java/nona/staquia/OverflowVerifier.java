package nona.staquia;

/** Checks the length of a position against the limits of its system. {@link Staquia} implements it. */
public interface OverflowVerifier {

    /**
     * {@return whether the position is longer than the maximum length of the system}
     *
     * @param position the position to check
     */
    boolean hasOverflow(Position position);

    /**
     * {@return whether the position reached the threshold}: valid, but the list should be spaced again soon.
     *
     * @param position the position to check
     */
    boolean isThresholdReached(Position position);
}
