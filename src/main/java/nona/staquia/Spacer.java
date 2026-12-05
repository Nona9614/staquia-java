package nona.staquia;

import java.util.List;
import java.util.Optional;

/** Plans the positions of many items at once. {@link Staquia} implements it. */
public interface Spacer {

    /**
     * {@return {@code count} positions spread evenly between two others}, at most 2 digits longer than {@code N}; empty
     * if they don't fit. Deterministic.
     *
     * @param left  the position before them
     * @param right the position after them
     * @param count how many positions
     */
    Optional<List<Position>> spread(Position left, Position right, int count);

    /**
     * {@return whether {@code count} positions fit stacked from {@link Forger#start()}}: empty when they do, else the
     * error at the edge of {@code N}.
     *
     * @param count how many positions
     */
    Optional<SystemOverflowError> stackRoom(int count);
}
