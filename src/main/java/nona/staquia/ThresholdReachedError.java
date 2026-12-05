package nona.staquia;

/**
 * A new position <b>reached</b> the threshold length of the system: an early warning before the overflow. The position
 * is still valid and comes inside the error, so it can be used, but it is time to space the positions again
 * ({@link LexicalList#repair}).
 *
 * @param position  the new position, valid
 * @param length    its length
 * @param threshold the threshold length of the system
 */
public record ThresholdReachedError(Position position, int length, int threshold) implements PositionError {

    @Override
    public String message() {
        return "The position \"" + position + "\" with '" + length + "' reached the threshold '" + threshold + "'.";
    }

    /** {@return the {@link #message()}} */
    @Override
    public String toString() {
        return message();
    }
}
