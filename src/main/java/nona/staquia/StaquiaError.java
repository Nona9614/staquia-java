package nona.staquia;

/**
 * Any error of the library, returned inside a {@link Result} (never thrown): match the types that implement it to know
 * which one it is. Every error keeps the data that explains it as record components, so it compares by value and works
 * in patterns such as {@code case ThresholdReachedError(var position, var length, var threshold) -> ...}.
 *
 * <p>{@code toString()} is the {@link #message()}.</p>
 */
public sealed interface StaquiaError permits PositionError, CreateError, LexicalError {

    /** {@return what failed and how to fix it} */
    String message();
}
