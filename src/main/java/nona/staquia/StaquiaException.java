package nona.staquia;

/**
 * Thrown only when you ask for it: by {@link Result#expect(String)} and {@link Result#unwrap()} on a failed result. The
 * library itself never throws for a failed operation.
 */
public final class StaquiaException extends IllegalStateException {
    private static final long serialVersionUID = 1L;

    /** The error of the result, usually a {@link StaquiaError} to match. */
    private final transient Object error;

    /**
     * Creates the exception for a failed result.
     *
     * @param message what failed
     * @param error   the error of the result
     */
    public StaquiaException(String message, Object error) {
        super(message);
        this.error = error;
    }

    /** {@return the error of the result, usually a {@link StaquiaError} to match} */
    public Object error() {
        return error;
    }
}
