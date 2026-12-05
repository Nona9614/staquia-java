package nona.staquia;

/**
 * Any error of the position functions ({@code start}, {@code next}, {@code previous}, {@code core}, {@code forge}):
 * {@link SystemOverflowError}, {@link ThresholdReachedError}, {@link CollisionRiskError}, {@link SystemMismatchError}
 * or {@link InvalidCharacterError}.
 */
public sealed interface PositionError extends StaquiaError
        permits SystemOverflowError, ThresholdReachedError, CollisionRiskError, SystemMismatchError,
        InvalidCharacterError {

    /** {@return the position the error is about; {@code null} only for an {@link InvalidCharacterError}} */
    Position position();

    /**
     * {@return whether the error still carries a valid position} ({@link ThresholdReachedError} and
     * {@link CollisionRiskError}): a warning to space the positions again soon, the position can be used.
     */
    default boolean isWarning() {
        return this instanceof ThresholdReachedError || this instanceof CollisionRiskError;
    }
}
