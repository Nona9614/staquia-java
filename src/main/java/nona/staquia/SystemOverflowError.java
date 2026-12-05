package nona.staquia;

/**
 * There is no valid position to create: the positions must be spaced again ({@link LexicalList#repair}).
 *
 * <p>The new position would be longer than the max length {@code ln + lz} of the system ({@code direction} is
 * {@code null}): {@code position} is the position that caused it, up to the first digit beyond the limit, and
 * {@code length} its full length.</p>
 * <p>Or {@code next} was asked for an {@code N} that is already the last value, or {@code previous} for one that is
 * already the first value ({@code direction} tells which): {@code position} is the reference position.</p>
 *
 * @param position  the position that caused it
 * @param length    the length of the position
 * @param limit     the max length of the system, {@code ln + lz}
 * @param direction the direction that has no value left, or {@code null} for a position that is too long
 */
public record SystemOverflowError(Position position, int length, int limit, Direction direction)
        implements PositionError {

    @Override
    public String message() {
        if (direction == null) {
            var more = length > position.length() ? "..." : "";
            return "The position \"" + position + more + "\" caused an overflow as its length '" + length
                    + "' is bigger than the allowed system length '" + limit + "'.";
        }
        return direction == Direction.NEXT
                ? "The position \"" + position + "\" has no next value as its 'n' section is already the last value of the system."
                : "The position \"" + position + "\" has no previous value as its 'n' section is already the first value of the system.";
    }

    /** {@return the {@link #message()}} */
    @Override
    public String toString() {
        return message();
    }
}
