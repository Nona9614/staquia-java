package nona.staquia;

/**
 * The random digits of the noise don't fit whole in {@code ln + lz}. The position is valid and keeps the order, but
 * with only {@code random} random digits, so it is more likely to be equal to a position created at the same time by
 * another client. A warning, like {@link ThresholdReachedError}: space the positions again.
 *
 * @param position the new position, valid
 * @param random   how many random digits fit
 */
public record CollisionRiskError(Position position, int random) implements PositionError {

    @Override
    public String message() {
        return "The position \"" + position + "\" only has room for " + random
                + " of its random digits, so it is more likely to collide with a position created at the same time.";
    }

    /** {@return the {@link #message()}} */
    @Override
    public String toString() {
        return message();
    }
}
