package nona.staquia;

/**
 * The position was created by a system with a different configuration ({@code zero}, {@code first}, {@code last} or
 * {@code ln}). Each configuration gives the digits a different meaning, so mixing them would create invalid positions.
 * Systems with the same configuration share positions.
 *
 * @param position the position of the other system
 */
public record SystemMismatchError(Position position) implements PositionError {

    @Override
    public String message() {
        return "The position \"" + position
                + "\" was created by a system with a different configuration, positions of different systems can't be mixed.";
    }

    /** {@return the {@link #message()}} */
    @Override
    public String toString() {
        return message();
    }
}
