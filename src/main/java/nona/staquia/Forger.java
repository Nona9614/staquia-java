package nona.staquia;

import java.util.List;

/**
 * Creates and reads positions. {@link Staquia} implements it; depend on this interface to swap the system in your own
 * code (a fake in your tests, a decorator that logs). Every method returns a {@link Result} with the position or the
 * reason it could not be created.
 */
public interface Forger {

    /** {@return the first position of a list: the middle digit repeated in the whole {@code N}} */
    Result<Position, PositionError> start();

    /**
     * {@return the position right after another: {@code N + 1}}, so stacking never makes positions longer.
     *
     * @param reference the position before the new one
     */
    Result<Position, PositionError> next(Position reference);

    /**
     * {@return the position right before another: {@code N - 1}}
     *
     * @param reference the position after the new one
     */
    Result<Position, PositionError> previous(Position reference);

    /**
     * {@return a position between two others, in either order}
     *
     * @param before one neighbor
     * @param after  the other neighbor
     */
    Result<Position, PositionError> core(Position before, Position after);

    /**
     * {@return the position of a string}, checking that every character is a digit of the system. Check positions
     * coming from outside (an API, a form, the database) with it; a short string is completed with zeroes.
     *
     * @param text the stored position
     */
    Result<Position, PositionError> forge(String text);

    /**
     * {@return the position of its digits} ({@link Position#digits()}), {@code N} followed by {@code Z}, the most
     * significant first.
     *
     * @param digits the digits, from {@code 0} to {@code base - 1}
     */
    Result<Position, PositionError> fromDigits(List<Integer> digits);
}
